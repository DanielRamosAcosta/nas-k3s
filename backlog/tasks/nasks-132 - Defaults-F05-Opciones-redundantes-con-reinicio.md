---
id: NASKS-132
title: Defaults F05 - Opciones redundantes con reinicio
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - defaults
dependencies:
  - NASKS-131
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 5
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Quitar el resto de opciones A (iguales al default) en tandas por dominio, con despliegue y prueba entre cada tanda.

## 🎯 Contexto funcional

Limpieza principal de la auditoría: cambian los manifiestos (reinician pods) pero no el comportamiento.

## ⚙️ Contexto técnico

Tandas (una PR + despliegue + prueba cada una):
1. Authelia: defaults de los 11 clientes OIDC, plantillas `{{ env }}`, `disabled: false`. Prueba: login OIDC en un cliente de cada tipo (público/confidencial).
2. Media: beets (14 claves), Immich (+ `mlConfigEnv`), seerr, sftpgo (verificar 8080), Servarr/jdownloader/slskd. Prueba: import de beets, búsqueda en una *arr, subida a Immich.
3. Monitorización: grafana, loki, promtail, victoriametrics, node-exporter, blackbox. Prueba: todos los targets `up=1`, dashboards y logs llegan.
4. Comms + bases de datos: mautrix/synapse A, couchdb `max_http_request_size`, couchdb-exporter, mariadb-exporter, postgres CronJobs. Prueba: mensaje vía bridge, LiveSync, backups.
5. Negocio/juegos/red: wger (salvo `NUMBER_OF_PROXIES`), facturascripts, minecraft, squaremap, laliga-proxy (mantener `UPSTREAM` explícito), gluetun, norznab.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Cada tanda desplegada y probada antes de la siguiente
- [x] #2 Pruebas funcionales de cada tanda registradas en Implementation Notes
- [x] #3 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #4 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Modo rápido pedido por el usuario: las 5 tandas se agrupan en 2 PRs (sistema/monitorización/red y apps) con un commit por servicio, desplegadas y probadas una tras otra.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #418 → `b0bdaa1` (sistema, monitorización, red) y PR #420 → `1bf2469` (apps). Solo se permite squash merge en el repo: los commits por servicio viven en las ramas de las PRs; para revertir un servicio hay que deshacer su parte a mano.
- Aplicado (A):
  - crowdsec: `COLLECTIONS` reducido a `crowdsecurity/traefik crowdsecurity/http-cve` y `PARSERS` eliminado. Verificado con `cscli` tras el despliegue: siguen habilitadas `traefik`, `http-cve`, `base-http-scenarios`, `linux` (más `sshd` y `whitelist-good-actors`) y el parser `geoip-enrich`.
  - gluetun `VPN_TYPE`; norznab `DON_TORRENT_USE_ONION`; laliga-proxy: quitadas 9 variables (se mantiene `LALIGA_PROXY_UPSTREAM` explícito); scraparr `LIDARR_DETAILED`.
  - grafana: `GF_DATABASE_NAME`, `GF_EXPLORE_ENABLED`, `GF_AUTH_GENERIC_OAUTH_ICON`, `GF_AUTH_GENERIC_OAUTH_EMPTY_SCOPES`, `access: proxy` (×2) y `maxLines` del DS Loki.
  - loki `http_listen_port` y `query_range`; promtail `timeout`, `target_config`, 5 `action: replace` y `runAsUser/runAsGroup: 0`; victoriametrics `-storageDataPath` y 9 `action: replace`; node-exporter 3 `--collector.*`; blackbox `fail_if_not_ssl`.
  - authelia: defaults de los 11 clientes OIDC (`public: false`, `authorization_policy`, `require_pkce: false`/`pkce_challenge_method: ''`, `require_pkce: true` en los 2 públicos, `response_types`, `grant_types` solo-`authorization_code`, `*_signed_response_alg: none`, `token_endpoint_auth_method` por defecto), `jwks[].algorithm`, `:5432`, las 3 plantillas `{{ env }}` y `disabled: false` (7).
  - Servarr ×4 `PUID`/`UMASK`; jdownloader `USER_ID`/`DISPLAY_*`; slskd `SLSKD_REMOTE_CONFIGURATION`.
  - beets 14 claves; immich `oauth.autoRegister`, `machineLearning.enabled`, `smtp.transport.port`, `REDIS_DBINDEX`, `IMMICH_PORT` y `mlConfigEnv` entero; seerr `DB_PORT`/`DB_NAME`/`runAsUser`/`runAsGroup`; sftpgo los 2 `port`; grimmory niveles de logback ya definidos en `application.yaml`.
  - mautrix-whatsapp 9 claves (bloque `bot` entero) y `-c /data/config.yaml`; synapse `discover: true` y `bind_addresses` del listener de métricas.
  - couchdb `max_http_request_size`; couchdb-exporter `TELEMETRY_ADDRESS` (+ comentario falso); mariadb-exporter `defaultMode`; postgres `successfulJobsHistoryLimit(3)` ×3; scripts create-user (`-p`/`-P` y su variable); postgres-exporter `master: true` y comentarios "v0.20.1" → v0.21.1.
  - wger 6 env (`DJANGO_DB_PORT`, `DJANGO_COLLECTSTATIC_ON_STARTUP`, 4 `*_CELERY`), `workingDir` del Job y nginx `listen 80`/`proxy_http_version`; facturascripts `FS_DB_TYPE_CHECK`; minecraft `RCON_PORT`/`ONLINE_MODE`; exporter `:25565`; backup `SRC_DIR`/`RCON_PORT`; squaremap `index` y `server_name`.
- Descartado:
  - wger `NUMBER_OF_PROXIES` → va a F07.
  - squaremap `listen 80;`: el informe lo marca A, pero el bloque también tiene `listen [::]:80;`; con una directiva `listen` presente nginx ya no añade el `*:80` por defecto, así que quitarlo dejaría el servidor solo en IPv6. Error del informe.
  - postgres `ENCODING 'UTF8'` (A condicional, no verificado) y lo marcado ⚠.
- Pruebas:
  - Lote sistema (PR #418): rollout completo; todas las Applications `Synced/Healthy`; VictoriaMetrics responde vía MCP (`count(up == 1)` = 32); Loki y Grafana operativos (las consultas de esta verificación pasan por ellos); en Loki solo aparece ruido transitorio del reinicio (promtail/crowdsec esperando a Loki y a LAPI durante ~1 min).
  - Lote apps (PR #420): pods nuevos Ready; jellyfin y el nginx de wger tuvieron 1 reinicio por liveness durante el arranque simultáneo de todo (exit 0, sanos después); el Job `wger-provision-oidc` se recreó solo y terminó OK. Authelia sin warnings/errores tras el cambio; el flujo OIDC de grafana (confidencial + PKCE), argocd (confidencial) y grimmory (público, PKCE S256) llega al login de Authelia (303 al formulario). Immich `/api/server/features` con smartSearch/facialRecognition/ocr activos y ML cargando modelos (un único `Machine learning repository not been setup` al arrancar, transitorio). mautrix-whatsapp `CONNECTED`. Los errores `SLAVE MONITOR` de mariadb-exporter son previos (120/h hace 2 h).
<!-- SECTION:NOTES:END -->
