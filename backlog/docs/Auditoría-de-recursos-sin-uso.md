---
id: doc-9
title: Auditoría de recursos sin uso
---
# Auditoría de recursos sin uso

Fecha: 2026-12-08 · Base: `main` = `d526cae` (rama `manifests` = `deploy: d526cae`) + clúster en vivo (solo lectura).

Motivación: el Middleware `authelia-forwardauth` estuvo meses desplegado sin referencias (eliminado en #444). Se buscó todo lo análogo en 8 categorías, cada una revisada por un subagente sobre todo `lib/`, `environments/`, la rama `manifests` y el clúster. No se ha borrado nada.

Leyenda: **Confianza** seguro = ningún consumidor posible; dudoso = podría consumirlo algo fuera del repo (cliente externo, CLI, app móvil, config en la BBDD de la app) o es decisión de diseño. **Riesgo** = qué se rompe en el peor caso al borrarlo.

## ⚠ Prioritario (seguridad)

1. **Secret `system/crowdsec-lapi-secrets` en claro en la rama `manifests` de un repo PÚBLICO.** El chart de crowdsec genera un `Secret` (no SealedSecret) con `csLapiSecret` y `registrationToken`; CI lo exporta en base64 a `manifests` en cada deploy (último: `ec339d6`), y como el chart lo regenera aleatoriamente, el historial público acumula un valor distinto por deploy. Evidencia: `gh repo view --json visibility` → `PUBLIC`; `manifests/crowdsec/Secret-crowdsec-lapi-secrets.yaml` tiene `kind: Secret` con `data:`. Impacto acotado (LAPI solo es accesible dentro del clúster), pero son credenciales publicadas. Arreglo: sellar el valor y que el chart use un Secret existente (o filtrar el Secret del render), y rotar tras el cambio.
2. **ClusterRoleBinding `admin-user` → `cluster-admin`** para el SA `dashboard/admin-user`, resto del Kubernetes Dashboard (#27), fuera de ArgoCD. Ni el namespace `dashboard` ni el SA existen, así que hoy no da nada, pero quien cree `ns/dashboard` + SA `admin-user` obtiene cluster-admin. Evidencia: `kubectl get clusterrolebinding admin-user` → roleRef `cluster-admin`, subject `dashboard/admin-user`; `kubectl get ns dashboard` → NotFound; no está en `manifests`. Confianza: seguro. Riesgo al borrar: nulo.

## 1. Drift en el clúster (no gestionado por ArgoCD)

| Recurso | Evidencia | Confianza | Riesgo |
|---|---|---|---|
| ClusterRoleBinding `admin-user` | ver Prioritario #2 | seguro | nulo |
| ClusterRole + ClusterRoleBinding `kubernetes-dashboard-metrics-scraper` | etiqueta `helm.sh/chart: kubernetes-dashboard-7.13.0`, SA inexistente, no en manifests | seguro | nulo |
| ConfigMap `auth/satph-config-env` | `app=satph`, Application `satph` NotFound, servicio eliminado en `115407a7` | seguro | nulo |
| Roles Postgres `koel` y `mediamanager` | `pg_roles` con login; sin BBDD, sin objetos, sin sesiones; `git log --all -G 'koel\|mediamanager'` vacío | seguro | bajo (y reduce superficie: pueden conectar a la BBDD `postgres` con contraseñas fuera de git) |
| Filas OAuth2 de 3 client_ids inexistentes en la BBDD `authelia` (Synapse antiguo, Gitea, otro) | `oauth2_consent_session` / `oauth2_authorization_code_session` | seguro | nulo (datos, ignorable) |
| Dumps manuales `facturascripts-pre2026-*` y `plugins-pre2026-*` en `/cold-data/postgres-backups/` (~4 MB, 2026-07-12) | fuera de `logical/`, nada los referencia | dudoso (copia intencionada pre-upgrade) | bajo |

## 2. Helpers de Jsonnet

| Qué | Dónde | Evidencia | Confianza | Riesgo |
|---|---|---|---|---|
| Módulo `u.command` (`jq.merge`) | `lib/utils/command.libsonnet`, `lib/utils.libsonnet:2,42` | `git grep 'u\.command\|jq\.merge'` → 0 usos; patrón jq-merge muerto desde #37/#38 | seguro | bajo |
| `sealedSecret.forTls` | `lib/utils/sealedSecret.libsonnet:25-35` | 0 usos; último consumidor retirado en #271 | seguro | bajo |
| `ingressRoute.tlsStore` | `lib/utils/ingressRoute.libsonnet:2-13` | 0 usos; solo se usa `tlsStoreGenerated` | seguro | bajo |
| `sealedSecret.wide.forFile` | `lib/utils/sealedSecret.libsonnet:77-91` | 0 usos (los 4 `forFile` son strict) | seguro | bajo (actualizar AGENTS.md) |
| `probes.withStartup.tcp/.exec`, `probes.stateful.http/.exec` | `lib/utils/probes.libsonnet:63-71` | 0 usos | seguro sin uso / dudoso quitarlos (API simétrica a propósito) | bajo |
| Alias `u.labelApp` | `lib/utils.libsonnet:23` | 0 usos; internamente se usa `core.labelApp` | dudoso (AGENTS.md/README lo documentan) | bajo |
| 11 `local` sin usar (`k.core.v1.*` y un `this`) | jdownloader:9, norznab:10, invidious:11,18, blackbox-exporter:9, loki:9,12, nut-exporter:10,11, cloudflare:9, probes:2 | cada nombre solo aparece en su declaración | seguro | nulo (render idéntico) |
| `lib/k.libsonnet` | importado solo por `probes.libsonnet` para el `container` sin usar | al quitar ese local queda sin import | seguro | nulo |

No hay `import`/`importstr` cuyo resultado no se use.

## 3. Recursos en `manifests` sin consumidor

No hay ConfigMaps, Secrets, SealedSecrets, Middlewares ni PVCs huérfanos (los 4 Middlewares los usan couchdb e immich; no hay PVC/PV).

| Recurso | Evidencia | Confianza | Riesgo |
|---|---|---|---|
| Pods de test Helm `system/crowdsec-test-agent`, `crowdsec-test-lapi-up` | `helm.sh/hook: test`; ArgoCD no los crea (NotFound) | seguro | bajo (filtrar en `crowdsec.libsonnet`) |
| Service `kube-system/sealed-secrets-metrics` | sin anotación de scrape ni target en `up{}` | seguro | bajo (filtrar del render del chart) |
| Service `system/crowdsec-agent-service` | su único consumidor es el pod de test; las métricas van por anotación del pod | dudoso (ligado a `agent.metrics.enabled`) | bajo |
| ApplicationSet controller (Deployment, Service, SA, Role, RoleBinding) | `kubectl get applicationsets -A` → 0 | dudoso (componente del chart; hay que ver si admite desactivarlo) | bajo-medio |
| Service `media/beets` | sin IngressRoute ni DNS referenciado | dudoso (probable `port-forward` manual) | bajo |

## 4. Claves de secretos

Las claves de los 26 `*.secrets.json` se referencian todas; los 62 SealedSecrets del repo coinciden 1:1 con el clúster.

| Qué | Dónde | Evidencia | Confianza | Riesgo |
|---|---|---|---|---|
| Clave `form_secret` | `synapse.secrets.json` → `matrix-synapse-sealed-secret` (`synapse.libsonnet:65`) | `homeserver.yaml` lee `macaroon_secret_key`, `registration_shared_secret`, `oidc_client_secret` pero no `form_secret`; `form_secret_path` se quitó en #420 | seguro | bajo |
| Volumen `facturascripts-shared-sealed-secret` declarado y nunca montado | `facturascripts.libsonnet:53` | único volumen secret sin `volumeMount` en todos los pod specs; sobra desde #386 (la clave sí se usa por env) | seguro | bajo |
| `COUCHDB_SECRET` inyectado en `Job/couchdb-create-user-obsidian` | `couchdb.libsonnet:115` | `couchdb.create-user.sh` solo usa `COUCHDB_USER`/`COUCHDB_PASSWORD` | seguro | bajo (acotar el env al Job) |
| `OIDC_CLIENT_SECRET` inyectado en `wger`, `wger-celery-beat`, `wger-celery-worker` | `wger.libsonnet:41` | solo lo lee `Job/wger-provision-oidc`; allauth toma el secret del SocialApp en BBDD | dudoso (no revisado todo allauth) | bajo (acotar al Job, no borrar la clave) |

## 5. Versiones (`lib/versions.json`, charts, Renovate)

| Qué | Evidencia | Confianza | Riesgo |
|---|---|---|---|
| Entrada `jq` (`lib/versions.json:186-189`) | `git grep 'versions.jq'` → 0; imagen ausente en manifests; último uso quitado en #38 | seguro | bajo |
| Repo Helm `stable` en `chartfile.yaml:3-4` | ningún `requires` usa `stable/`; repo deprecado | seguro | nulo |

Las otras 58 entradas, los 5 charts y las dependencias de `jsonnetfile.json` se usan. Aparte (no es "sin uso", afecta a Renovate): las imágenes de los charts (argocd, crowdsec, reloader, traefik, sealed-secrets) no las actualiza Renovate porque no hay manager para el `chartfile.yaml` de Tanka; `hotio/prowlarr` falta en la regla de versionado hotio; varias imágenes con tag de commit no están en la regla `loose`.

## 6. Authelia

Ningún cliente OIDC está huérfano: los 11 tienen su app desplegada, IngressRoute en el host de su `redirect_uri` y config apuntando a Authelia. Todos los `claims_policies`, `scopes`, `user_attributes` y las 19 claves del secrets se usan; no hay reglas `access_control` por dominio. Uso real medido en la BBDD `authelia` (Loki en nivel `info` ya no registra los logins correctos):

| Cliente | Último login | Confianza de "sin uso" | Riesgo al borrar |
|---|---|---|---|
| ArgoCD CLI (`authelia.config.yml:211`, `argocd.libsonnet:33`, clave `cli-client-id`) | 07-28; sin redirecciones a `localhost:8085` en 30 días | dudoso (CLI externa) | bajo-medio: rompe `argocd login --sso`. Candidato más claro |
| FacturaScripts (`:185`) | 07-12 (el tráfico de noviembre es de un crawler) | dudoso (plugin OIDC activo) | medio |
| Synapse (`:200`) | nunca desde `client_id: synapse` (10-12) | dudoso | **alto**: OIDC es el único login de Matrix. No borrar |
| Jellyfin, wger | 10-03 y 10-14 | dudoso | **alto**: son SSO-only |

Resto: SFTPGo, Immich, Grafana, Seerr y Grimmory se usan regularmente. Fuera de categoría: Grafana mapea un grupo `editors` que no tiene ningún usuario (`grafana.libsonnet:53`), y Authelia avisa del uso obsoleto de `offline_access` en ArgoCD, ArgoCD CLI y Grimmory, y de que a FacturaScripts le falta `audience`. Los errores `client_secret_basic` de SFTPGo son ruido: la librería `oauth2` de Go reintenta con `post` y el login se completa (302 en el mismo segundo).

## 7. Bases de datos

Lo declarado coincide con el clúster: 11 usuarios y BBDD de Postgres más `monitoring`, y MariaDB `grimmory`, CouchDB `obsidian-vault` y Valkey db0–db4, todos con app viva. El dump lógico cubre las 12 BBDD de Postgres. Lo sobrante está en la sección 1 (roles `koel`/`mediamanager`, dumps manuales). Además:

| Qué | Evidencia | Confianza | Riesgo |
|---|---|---|---|
| Extensiones `vector`, `vchord`, `cube` y `earthdistance` creadas en todas las BBDD (`postgres.create-user.sh:59-65`) | solo immich tiene columnas de esos tipos | seguro que solo las usa immich; dudoso que compense limpiarlo | bajo (immich debe conservarlas) |

Fuera de categoría, son huecos y no cosas que borrar:
- **MariaDB y CouchDB no tienen backup.** Hablamos de 1.9 GB del vault de Obsidian, y snapper no cubre `/data`.
- **MariaDB tiene bloqueado el host `10.42.1.1`.** Acumula 2805 conexiones abortadas, probablemente por la probe TCP.

## 8. Observabilidad

Los 4 dashboards y las 11 alertas viven solo en la BBDD de Grafana. Todas las alertas devuelven series; el único contact point se usa.

| Qué | Evidencia | Confianza | Riesgo |
|---|---|---|---|
| Scrape de immich `:8081`: `up=0` desde 2026-11-18, tras el bump a v3.4.2 (#349) | único `up==0` del clúster; `/metrics` responde 400 | seguro que está roto (hay que decidir entre arreglarlo y quitarlo) | bajo |
| Paneles "Users" (dashboard immich) y "👥 Usuarios" (vanity) | `immich_users_total` sin datos, porque salía del endpoint roto | seguro | bajo |
| Jobs `kubernetes-apiservers` y `kubernetes-nodes` duplicados (`victoriametrics.yml:4-30`) | en k3s exponen el mismo registro; 62 % de las series y ninguna consulta los usa | seguro el duplicado; dudoso quitar ambos | bajo (quitar uno elimina el 31 % de las series) |
| Panel "Error Logs" del dashboard Main | filtra `namespace="dashboard"` y `service_name!="merge-config"`, que ya no existen, y omite 5 namespaces | seguro los filtros; dudoso la omisión | bajo |
| Series de Promtail históricas | última muestra hace ~5,5 h; retención 100y | seguro | nulo (solo aviso) |
| Permisos `tokenreviews`/`subjectaccessreviews` de kube-state-metrics (`kube-state-metrics.libsonnet:56-57`) | no hay `--auth-filter` ni kube-rbac-proxy | dudoso (sin contrastar upstream) | bajo-medio (si falla, se pierden las métricas `kube_*`) |
| 14 exporters y las sondas blackbox sin alerta ni panel | `up=1` pero nada los consulta | dudoso (se recogen a propósito para diagnóstico manual) | bajo-medio |

## 9. Ficheros sueltos y Applications de ArgoCD

Todos los ficheros de recursos de `lib/` se cargan vía `import`/`importstr`. Los 9 entornos están desplegados. Las 46 Applications coinciden 1:1 entre manifests, directorios y clúster.

| Qué | Evidencia | Confianza | Riesgo |
|---|---|---|---|
| Nombres `-0` caducados en `scripts/navidrome-clean-rated.sh:7`, `scripts/lidarr-empty-artists.sh:5`, `.claude/agents/{lidarr-manager,beets-tagger,slskd-manager}.md` | esas apps ya son Deployments | seguro que están rotos | corregir a `deploy/<app>`, no borrar |
| Restos de Kubernetes Dashboard en `scripts/golden-diff.sh:20-21`, `AGENTS.md:124` y `README.md`; además el README cita Traefik 36.3.0 y `u.pv`/`u.pvc` | no existe ni el chart ni el módulo | seguro | nulo |
| JSON Schemas `*.config.schema.json` (slskd, beets, immich, invidious, sftpgo; unos 170 KB) | solo los referencia `$schema` del editor | dudoso (sirven para el autocompletado) | nulo |
| `scripts/golden-export.sh` y `scripts/golden-diff.sh` | nada los referencia | dudoso (útiles para la migración a cdk8s) | nulo |

Documentación desactualizada, en AGENTS.md:
- describe el patrón de merge con jq, que ya no se usa;
- lista `wide.forFile`;
- recomienda `u.labelApp()`;
- sitúa `versions.json` en `environments/`, cuando está en `lib/`.

## PRs propuestas

1. **`fix(crowdsec)`: sellar el Secret de la LAPI.** Es lo prioritario. Hay que sellar `csLapiSecret`/`registrationToken` (o filtrarlo del render y usar un Secret existente), rotar los valores y, de paso, filtrar los pods de test de Helm.
2. **Limpieza manual del clúster, sin PR y con confirmación previa:**
   - borrar el ClusterRoleBinding `admin-user`;
   - borrar el ClusterRole y el ClusterRoleBinding `kubernetes-dashboard-metrics-scraper`;
   - borrar el ConfigMap `auth/satph-config-env`;
   - `DROP ROLE koel, mediamanager`;
   - decidir qué hacer con los dumps de `pre2026`.
3. **`chore(utils)`: helpers muertos.** Incluye:
   - `u.command`;
   - `forTls`;
   - `tlsStore`;
   - `wide.forFile`;
   - los 11 locals;
   - `lib/k.libsonnet`;
   - la entrada `jq` de `versions.json`;
   - el repo `stable` de `chartfile.yaml`.

   El render sale idéntico. El mismo PR actualiza AGENTS.md y README (jq-merge, `labelApp`, la ruta de `versions.json`, el Dashboard).
4. **`chore(secrets)`: inyecciones sobrantes.** Incluye:
   - la clave `form_secret` de Synapse;
   - el volumen sin montar de FacturaScripts;
   - acotar `COUCHDB_SECRET` y `OIDC_CLIENT_SECRET` a los contenedores que los usan.

   Provoca reinicios de synapse, facturascripts y wger.
5. **`chore(charts)`: objetos de chart sin consumidor.** Incluye el Service `sealed-secrets-metrics` y, si el chart lo permite, el ApplicationSet controller.
6. **`fix(monitoring)`:** arreglar o quitar el scrape de immich `:8081` y quitar el job `kubernetes-apiservers`, que está duplicado. El panel Error Logs y los paneles de usuarios de immich se arreglan en Grafana, porque esos dashboards no están en git.
7. **`fix(scripts)`:** los nombres `-0` de scripts y agentes.
8. **Decisiones de producto, a tu criterio:**
   - quitar el cliente ArgoCD CLI;
   - mantener o quitar FacturaScripts OIDC;
   - quitar las extensiones de Postgres de las BBDD que no son de immich;
   - `u.labelApp` y las probes simétricas;
   - los JSON Schemas;
   - los exporters sin panel.
9. **Fuera del alcance de esta auditoría, como tareas aparte:**
   - backup de MariaDB y CouchDB;
   - el bloqueo de host en MariaDB;
   - Renovate para los charts de Helm.

## Estado y decisiones (2026-12-13)

- **Hecho**: Secret de la LAPI de crowdsec sellado y CI que rechaza Secrets en claro (#456); restos del Kubernetes Dashboard, CRDs de Kong y ConfigMap `satph-config-env` borrados (#458, #459); roles `koel`/`mediamanager` y dumps `*-pre2026-*` borrados a mano.
- **Correcciones al informe**: los errores `client_secret_basic` de SFTPGo son ruido (reintenta con `post`); el resto de dudas se investigó a fondo y está resuelto en la tarea de abajo.
- **Decisiones y plan de PRs**: NASKS-151 (Aplicar las decisiones de la auditoría de recursos sin uso).
- **Tareas derivadas**: NASKS-148 (Arreglar el login OIDC de FacturaScripts), NASKS-147 (Actualizar los charts de Helm con Renovate), NASKS-149 (Backup de data a cold-data), NASKS-150 (Graficar y alertar las métricas de los exporters), NASKS-153 (Migrar la generación de Applications de Argo CD a ApplicationSet).
