local secrets = import 'crowdsec.secrets.json';
local postgresSecrets = import 'databases/postgres/postgres.secrets.json';
local tanka = import 'github.com/grafana/jsonnet-libs/tanka-util/main.libsonnet';
local u = import 'utils.libsonnet';

local helm = tanka.helm.new(std.thisFile);
local crowdsecConfig = importstr './config.yaml';
local couchDbConfig = importstr './couchdb-http-auth-bf.yaml';
local seerrApiWhitelist = importstr './seerr-api-whitelist.yaml';

{
  new():: helm.template('crowdsec', '../../../charts/crowdsec', {
    namespace: 'system',
    // The chart's `helm test` pods; Argo CD never runs them.
    skipTests: true,
    values: {
      // Without this the chart renders crowdsec-lapi-secrets with random values on
      // every export (its lookup of the live Secret can't reach the cluster), which
      // publishes them in plain text and restarts the LAPI on each deploy.
      secrets: {
        externalSecret: { name: 'crowdsec-lapi-sealed-secret' },
      },
      config: {
        'config.yaml.local': crowdsecConfig,
        parsers: {
          's02-enrich': {
            'seerr-api-whitelist.yaml': seerrApiWhitelist,
          },
        },
        scenarios: {
          'couchdb-http-auth-bf.yaml': couchDbConfig,
        },
      },
      lapi: {
        // Scrape cs_* metrics (:6060) via VictoriaMetrics kubernetes-pods job.
        podAnnotations: {
          'prometheus.io/scrape': 'true',
          'prometheus.io/port': '6060',
        },
        persistentVolume: {
          data: { enabled: false },
          config: { enabled: false },
        },
        storeCAPICredentialsInSecret: true,
        storeLAPICscliCredentialsInSecret: true,
        env: [
          {
            name: 'DB_PASSWORD',
            valueFrom: {
              secretKeyRef: {
                name: 'crowdsec-shared-sealed-secret',
                key: 'USER_PASSWORD',
              },
            },
          },
          { name: 'ENROLL_INSTANCE_NAME', value: 'nas-k3s' },
          {
            name: 'ENROLL_KEY',
            valueFrom: { secretKeyRef: { name: 'crowdsec-console-sealed-secret', key: 'CROWDSEC_CONSOLE_ENROLLMENT_KEY' } },
          },
          {
            name: 'BOUNCER_KEY_traefik',
            valueFrom: { secretKeyRef: { name: 'crowdsec-bouncer-key-sealed-secret', key: 'BOUNCER_KEY' } },
          },
        ],

        resources: {
          requests: { cpu: '100m', memory: '200Mi' },
          limits: { cpu: '500m', memory: '500Mi' },
        },
      },

      // --- Agent -----------------------------------------------------------

      agent: {
        // Scrape cs_* parser/acquisition metrics (:6060).
        podAnnotations: {
          'prometheus.io/scrape': 'true',
          'prometheus.io/port': '6060',
        },
        additionalAcquisition: [
          {
            source: 'loki',
            url: 'http://loki.monitoring.svc.cluster.local:3100/',
            query: '{namespace="system",pod=~"traefik-.*"}',
            labels: { type: 'traefik' },
          },
        ],

        env: [
          {
            name: 'COLLECTIONS',
            value: 'crowdsecurity/traefik crowdsecurity/http-cve',
          },
        ],
        resources: {
          requests: { cpu: '100m', memory: '150Mi' },
          limits: { cpu: '500m', memory: '300Mi' },
        },
      },
    },
  }) + {
    // Only the test pods above talk to it; the agent's metrics are scraped through its pod annotations.
    service_crowdsec_agent_service:: super.service_crowdsec_agent_service,
    lapiSealedSecret: u.sealedSecret.forEnvNamed('crowdsec-lapi-sealed-secret', {
      csLapiSecret: secrets.lapiCsLapiSecret,
      registrationToken: secrets.lapiRegistrationToken,
    }),
    consoleEnrollmentSealedSecret: u.sealedSecret.forEnvNamed('crowdsec-console-sealed-secret', {
      CROWDSEC_CONSOLE_ENROLLMENT_KEY: secrets.crowdsecConsoleEnrollmentKey,
    }),
    bouncerKeySealedSecret: u.sealedSecret.forEnvNamed('crowdsec-bouncer-key-sealed-secret', {
      BOUNCER_KEY: secrets.bouncerKey,
    }),
    postgresPasswordSealedSecret: u.sealedSecret.wide.forEnvNamed('crowdsec-shared-sealed-secret', {
      USER_PASSWORD: postgresSecrets.userCrowdsec,
    }),
  },
}
