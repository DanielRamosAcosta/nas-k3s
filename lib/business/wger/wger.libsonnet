local u = import '../../utils.libsonnet';
local versions = import '../../versions.json';
local secrets = import 'business/wger/wger.secrets.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local k = import 'github.com/grafana/jsonnet-libs/ksonnet-util/kausal.libsonnet';

local nginxConfContent = importstr './wger.nginx.conf';
local loginTemplateContent = importstr './wger.login.html';
local djangoSettingsCustom = importstr './wger.settings.custom.py';
local ssoAdapterContent = importstr './wger_sso_adapter.py';

{
  local deployment = k.apps.v1.deployment,
  local container = k.core.v1.container,
  local containerPort = k.core.v1.containerPort,
  local volume = k.core.v1.volume,
  local volumeMount = k.core.v1.volumeMount,
  local job = k.batch.v1.job,

  // Script que provisiona el SocialApp de allauth + hardening SSO-only (fila en Postgres,
  // fuera de git). Idempotente y reproducible desde cero. Se invoca via manage.py shell -c,
  // que lee los settings Django de env vars (no depende del entrypoint de la imagen).
  // Además anula toda contraseña local usable: mata el login local y, de paso, el password
  // reset de Django (PasswordResetForm.get_users omite las cuentas sin contraseña usable).
  // Y promociona a OIDC_ADMIN_USERNAME; en un rebuild desde cero esa cuenta no existe hasta
  // su primer login OIDC (se auto-aprovisiona), así que la promoción llega en el sync siguiente.
  // Los ficheros que se montan desde ConfigMaps se publican en la rama manifests, que es
  // pública: el porqué de este blindaje vive aquí y no en ellos.
  local provisionOidcSnippet = importstr './wger.provision-oidc.py',

  local staticVolumeName = 'static',
  local mediaVolumeName = 'media',
  local beatVolumeName = 'beat',

  // Override de settings (DJANGO_SETTINGS_MODULE=settings.custom) + módulo del adapter
  // social. Se montan en TODOS los contenedores que corren Django con esos settings
  // (web, celery worker/beat y el Job de provisión), si no fallarían con ImportError.
  // settings.custom abre SOLO el alta por login social, para auto-aprovisionar usuarios en
  // su primer login contra Authelia; el alta local sigue cerrada porque wger ata
  // is_open_for_signup a ALLOW_REGISTRATION (=False) vía su ACCOUNT_ADAPTER. El adapter
  // social vive en un módulo aparte porque no se puede importar al cargar los settings.
  // SOCIALACCOUNT_EMAIL_AUTHENTICATION(_AUTO_CONNECT) enlaza con una cuenta local que ya
  // tenga el mismo email verificado (Authelia envía email_verified) en vez de duplicarla.
  local djangoSettingsMounts(this) = [
    u.volumeMount.fromFile(this.djangoSettings, '/home/wger/src/settings'),
    u.volumeMount.fromFile(this.ssoAdapter, '/home/wger/src'),
  ],
  local djangoSettingsVolumes(this) = [
    u.volume.fromConfigMap(this.djangoSettings),
    u.volume.fromConfigMap(this.ssoAdapter),
  ],

  // OIDC_CLIENT_SECRET only reaches the provisioning Job: allauth reads the secret
  // from the SocialApp row that Job writes, not from the environment.
  local commonEnv(this) =
    u.envVars.fromConfigMap(this.configEnv) +
    std.filter(function(env) env.name != 'OIDC_CLIENT_SECRET', u.envVars.fromSealedSecret(this.sealedSecret)) +
    [u.envVars.fromSealedSecretKey('DJANGO_DB_PASSWORD', this.sealedSecretShared, 'USER_PASSWORD')] +
    [u.envVars.tz()],

  new():: {
    local this = self,

    deployment: deployment.new('wger', replicas=1, containers=[
                  // nginx sidecar listed FIRST so service.spec.ports[0] = 80 (used by ingressRoute)
                  container.new('nginx', u.image(versions.nginx.image, versions.nginx.version)) +
                  container.withPorts([containerPort.new('http', 80)]) +
                  container.withVolumeMounts([
                    u.volumeMount.fromFile(this.nginxConfig, '/etc/nginx/conf.d'),
                    volumeMount.new(staticVolumeName, '/wger/static') + volumeMount.withReadOnly(true),
                    volumeMount.new(mediaVolumeName, '/wger/media') + volumeMount.withReadOnly(true),
                  ]) +
                  u.probes.http('/', 80),

                  container.new('wger', u.image(versions.wger.image, versions.wger.version)) +
                  container.withPorts([containerPort.new('gunicorn', 8000)]) +
                  container.withEnv(commonEnv(this)) +
                  container.withVolumeMounts([
                    volumeMount.new(staticVolumeName, '/home/wger/static'),
                    volumeMount.new(mediaVolumeName, '/home/wger/media'),
                    // Override SSO-only del login: reemplaza el account/login.html de la imagen y
                    // solo ofrece el botón OIDC (sin formulario local, registro ni reset). Aunque se
                    // alcanzaran, no funcionarían: el Job de provisión anula las contraseñas locales.
                    u.volumeMount.fromFile(this.loginTemplate, '/home/wger/src/wger/core/templates/account'),
                  ] + djangoSettingsMounts(this)) +
                  u.probes.withStartup.http('/api/v2/version/', 8000),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromConfigMap(this.nginxConfig),
                  volume.fromEmptyDir(staticVolumeName),
                  u.volume.fromHostPath(mediaVolumeName, '/cold-data/wger/media'),
                  u.volume.fromConfigMap(this.loginTemplate),
                ] + djangoSettingsVolumes(this)),

    celeryWorker: deployment.new('wger-celery-worker', replicas=1, containers=[
                    container.new('wger-celery-worker', u.image(versions.wger.image, versions.wger.version)) +
                    container.withCommand(['/start-worker']) +
                    container.withEnv(commonEnv(this)) +
                    container.withVolumeMounts([
                      volumeMount.new(mediaVolumeName, '/home/wger/media'),
                    ] + djangoSettingsMounts(this)),
                  ]) +
                  deployment.spec.template.spec.withVolumes([
                    u.volume.fromHostPath(mediaVolumeName, '/cold-data/wger/media'),
                  ] + djangoSettingsVolumes(this)),

    celeryBeat: deployment.new('wger-celery-beat', replicas=1, containers=[
                  container.new('wger-celery-beat', u.image(versions.wger.image, versions.wger.version)) +
                  container.withCommand(['/start-beat']) +
                  container.withEnv(commonEnv(this)) +
                  container.withVolumeMounts([
                    volumeMount.new(beatVolumeName, '/home/wger/beat'),
                  ] + djangoSettingsMounts(this)),
                ]) +
                deployment.spec.template.spec.withVolumes([
                  u.volume.fromHostPath(beatVolumeName, '/data/wger/celery-beat'),
                ] + djangoSettingsVolumes(this)),

    provisionOidcJob: job.new('wger-provision-oidc') +
                      job.metadata.withAnnotationsMixin({
                        'argocd.argoproj.io/hook': 'PostSync',
                        'argocd.argoproj.io/hook-delete-policy': 'BeforeHookCreation',
                      }) +
                      job.spec.template.spec.withRestartPolicy('OnFailure') +
                      job.spec.template.spec.withVolumes(djangoSettingsVolumes(this)) +
                      job.spec.template.spec.withContainers([
                        container.new('provision-oidc', u.image(versions.wger.image, versions.wger.version)) +
                        container.withCommand(['python3', 'manage.py', 'shell', '-c', provisionOidcSnippet]) +
                        container.withEnv(commonEnv(this) + [
                          u.envVars.fromSealedSecretKey('OIDC_CLIENT_SECRET', this.sealedSecret, 'OIDC_CLIENT_SECRET'),
                        ]) +
                        container.withVolumeMounts(djangoSettingsMounts(this)),
                      ]),

    service: u.service.forWorkload(self.deployment) + u.metrics(port='8000', path='/prometheus/metrics'),

    nginxConfig: u.configMap.forFile('wger', 'default.conf', nginxConfContent),

    loginTemplate: u.configMap.forFile('wger', 'login.html', loginTemplateContent),

    djangoSettings: u.configMap.forFile('wger', 'custom.py', djangoSettingsCustom),

    ssoAdapter: u.configMap.forFile('wger', 'wger_sso_adapter.py', ssoAdapterContent),

    configEnv: u.configMap.forEnv(self.deployment, {
      TIME_ZONE: u.timezone,
      SITE_URL: 'https://gym.danielramos.me',
      CSRF_TRUSTED_ORIGINS: 'https://gym.danielramos.me',
      X_FORWARDED_PROTO_HEADER_SET: 'True',
      // Cloudflare + Traefik + sidecar nginx: DRF toma la IP del cliente de X-Forwarded-For[-3].
      NUMBER_OF_PROXIES: '3',

      ALLOW_REGISTRATION: 'False',
      ALLOW_GUEST_USERS: 'False',

      DJANGO_DEBUG: 'False',
      DJANGO_DB_ENGINE: 'django.db.backends.postgresql',
      DJANGO_DB_HOST: 'postgres.databases.svc.cluster.local',
      DJANGO_DB_DATABASE: 'wger',
      DJANGO_DB_USER: 'wger',
      DJANGO_PERFORM_MIGRATIONS: 'True',
      WGER_USE_GUNICORN: 'True',

      USE_CELERY: 'True',
      CELERY_WORKER_CONCURRENCY: '2',
      CELERY_BROKER: 'redis://valkey.databases.svc.cluster.local:6379/3',
      CELERY_BACKEND: 'redis://valkey.databases.svc.cluster.local:6379/4',
      DJANGO_CACHE_BACKEND: 'django_redis.cache.RedisCache',
      DJANGO_CACHE_LOCATION: 'redis://valkey.databases.svc.cluster.local:6379/2',
      DJANGO_CACHE_CLIENT_CLASS: 'django_redis.client.DefaultClient',

      SYNC_EXERCISES_CELERY: 'True',

      EXPOSE_PROMETHEUS_METRICS: 'True',

      // OIDC nativo vía django-allauth (proveedor genérico openid_connect contra Authelia).
      // client_id legible en claro; client_secret llega vía sealedSecret. El registro SocialApp
      // (fila en Postgres) lo provisiona el Job 'wger-provision-oidc' (hook PostSync de ArgoCD).
      WGER_SOCIAL_PROVIDERS: 'openid_connect',
      OIDC_SERVER_URL: 'https://auth.danielramos.me',
      OIDC_CLIENT_ID: 'wger',

      // SSO-only + auto-aprovisionamiento: settings.custom abre solo el alta social
      // (ver wger.settings.custom.py) para que cualquier usuario de Authelia se cree
      // la cuenta en su primer login. El alta local sigue cerrada.
      DJANGO_SETTINGS_MODULE: 'settings.custom',
      // Usuario (preferred_username de Authelia) que el Job marca como superuser/staff.
      OIDC_ADMIN_USERNAME: 'dani',

      ENABLE_EMAIL: 'True',
      EMAIL_HOST: 'smtp-relay.system.svc.cluster.local',
      EMAIL_PORT: '587',
      EMAIL_HOST_USER: '',
      EMAIL_HOST_PASSWORD: '',
      EMAIL_USE_TLS: 'False',
      FROM_EMAIL: 'NAS <nas@mail.danielramos.me>',
    }),

    sealedSecret: u.sealedSecret.forEnv(self.deployment, secrets.wger),

    sealedSecretShared: u.sealedSecret.wide.forEnvNamed('wger-shared-sealed-secret', { USER_PASSWORD: postgresSecrets.userWger }),

    // Login vía OIDC nativo (allauth) — sin forward-auth de Traefik. Ruta plana: ni la raíz ni
    // /api llevan auth de Traefik (wger gestiona su propia sesión; /api sigue usando tokens
    // propios de wger).
    ingressRoute: u.ingressRoute.from(self.service, 'gym.danielramos.me'),
  },
}
