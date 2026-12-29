---
id: NASKS-151
title: Aplicar las decisiones de la auditoría de recursos sin uso
status: Done
assignee: []
created_date: 2026-12-13 14:00
labels:
  - cleanup
  - security
  - monitoring
dependencies: []
references:
  - doc-9
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Aplicar, en 7 PRs por área, lo decidido con el usuario el 2026-12-13 sobre los hallazgos de doc-9 (Auditoría de recursos sin uso): código muerto, scripts rotos, secretos inyectados de más, objetos de charts sin uso, métricas rotas o duplicadas, una probe que hace que MariaDB bloquee al nodo, autolimpieza de crowdsec, avisos de Authelia y el endpoint de métricas de kube-state-metrics.

## 🎯 Contexto funcional

**Ya hecho** (no entra en esta tarea):

- Secret de la LAPI de crowdsec sellado y CI que rechaza Secrets en claro: NASKS-145 (Sellar el Secret de la LAPI de crowdsec y bloquear Secrets en claro en CI) (#456).
- Restos del Kubernetes Dashboard (RBAC con `cluster-admin`, 12 CRDs de Kong) y ConfigMap `satph-config-env`: NASKS-146 (Eliminar los restos del Kubernetes Dashboard) (#458, #459).
- Roles Postgres `koel` y `mediamanager` y los 4 dumps manuales `*-pre2026-*` de `/cold-data/postgres-backups/`, borrados a mano.
- Middleware `authelia-forwardauth` y `allowCrossNamespace` de Traefik (#444), y `default_redirection_url` de Authelia (#446).

**Se mantiene a propósito** (sin cambios):

- Cliente OIDC de ArgoCD CLI (se usa).
- Extensiones `vector`/`vchord`/`cube`/`earthdistance` en todas las BBDD de Postgres: documentado en `Docs/Postgres — restaurar desde un backup.md`.
- JSON Schemas `*.config.schema.json` (referencia para el editor).
- Todos los exporters (se usan para depurar): graficarlos y alertarlos en NASKS-150 (Graficar y alertar las métricas de los exporters).
- Service `media/beets` (se usa con port-forward) y scripts `golden-*.sh`.
- API simétrica de `u.probes` (`withStartup.tcp/.exec`, `stateful.http/.exec`).
- Controlador de ApplicationSet de Argo CD: la migración queda en NASKS-153 (Migrar la generación de Applications de Argo CD a ApplicationSet).
- Permisos `tokenreviews`/`subjectaccessreviews` de kube-state-metrics: pasan a usarse (PR 7).
- `cscli` se usa con `kubectl -n system exec -it deploy/crowdsec-lapi -- cscli …` (sin alias ni instalación local).

**Tareas aparte**: NASKS-148 (Arreglar el login OIDC de FacturaScripts), NASKS-147 (Actualizar los charts de Helm con Renovate), NASKS-149 (Backup de data a cold-data), NASKS-150 (Graficar y alertar las métricas de los exporters), NASKS-153 (Migrar la generación de Applications de Argo CD a ApplicationSet).

## ⚙️ Contexto técnico

### PR 1 — Helpers y documentación (render idéntico)

1. Quitar `u.command` (`lib/utils/command.libsonnet` y su import en `lib/utils.libsonnet`), `sealedSecret.forTls`, `ingressRoute.tlsStore`, `sealedSecret.wide.forFile` y el alias `u.labelApp`.
2. Quitar los 11 `local` sin uso: jdownloader:9, norznab:10, invidious:11 y 18, blackbox-exporter:9, loki:9 y 12, nut-exporter:10 y 11, cloudflare:9, probes:2; y `lib/k.libsonnet`, que se queda sin uso.
3. Quitar la entrada `jq` de `lib/versions.json` y el repo Helm `stable` de `chartfile.yaml`.
4. AGENTS.md y README: quitar el patrón "merge con jq", `wide.forFile` y `u.labelApp` (el ejemplo pasa a `u.Environment`), y corregir la ruta de `versions.json` (`lib/`, no `environments/`).

### PR 2 — Scripts y agentes

5. `<app>-0` → `deploy/<app>` en `scripts/navidrome-clean-rated.sh`, `scripts/lidarr-empty-artists.sh` y los agentes `.claude/agents/{beets-tagger,lidarr-manager,slskd-manager}.md` (las apps ya son Deployments).

### PR 3 — Secretos y objetos de charts

6. Synapse: quitar la clave `form_secret` (ninguna config la lee desde #420).
7. FacturaScripts: quitar el volumen `facturascripts-shared-sealed-secret`, declarado y nunca montado.
8. CouchDB: el Job `couchdb-create-user-obsidian` recibe solo `COUCHDB_USER`/`COUCHDB_PASSWORD`, no `COUCHDB_SECRET`.
9. wger: `OIDC_CLIENT_SECRET` solo en el Job `wger-provision-oidc` (allauth lee el secret del SocialApp en BBDD).
10. crowdsec: `skipTests: true` en el `helm.template` (pods de `helm test`, que ArgoCD nunca crea) y ocultar `service_crowdsec_agent_service` (solo lo usaban esos tests; las métricas van por la anotación del pod).
11. sealed-secrets: anotar el Service `sealed-secrets-metrics` para que VictoriaMetrics lo scrapee (métricas del controlador, p. ej. errores al descifrar).

### PR 4 — Monitorización

12. Immich: `IMMICH_HOST: '0.0.0.0'`, con comentario para quitarlo al subir a 4.0. El host por defecto `::` hace que el exporter monte `http://:::8081/` y responda 400 (bug de 3.4.2, arreglado en 4.0).
13. Quitar el job `kubernetes-apiservers` de `victoriametrics.yml` (duplicado exacto de `kubernetes-nodes`, ~31 % de las series) y, tras el despliegue, borrar sus series con `/api/v1/admin/tsdb/delete_series?match[]={job="kubernetes-apiservers"}` (~5 GB estimados).

### PR 5 — Probes y limpieza

14. MariaDB: probe `u.probes.stateful.exec(['mariadb-admin', 'ping', '--silent'])` en lugar de TCP. Las probes TCP del kubelet abren y cierran el 3306 sin autenticarse cada 10 s desde `10.42.1.1` (el bridge `cni0` del nodo) y MariaDB acaba bloqueando esa IP. Tras el despliegue, `mariadb-admin flush-hosts` una vez.
15. crowdsec: en `config.yaml`, `db_config.flush.agents_autodelete.login_password: 7d` y `bouncers_autodelete.api_key: 7d`; tras el despliegue, `cscli machines prune -d 168h --force` y `cscli bouncers prune -d 168h --force` (hoy 364 máquinas y 25 bouncers, solo 3 y 1 activos).

### PR 6 — Authelia

16. `response_types: ['code']` en ArgoCD, ArgoCD CLI y Grimmory, con un comentario de por qué. Sin él, Authelia avisa de `offline_access` en cada arranque (valida antes de aplicar el default) y avisa de que en el futuro será un error.
17. ArgoCD CLI: `grant_types: [authorization_code, refresh_token]`. Hoy no recibe refresh tokens (0 frente a 40 access tokens), por eso la sesión de la CLI caduca a menudo.
18. SFTPGo: `token_endpoint_auth_method: client_secret_basic` (el default del estándar y de Authelia; `client_secret_post` es "NOT RECOMMENDED" en RFC 6749). SFTPGo ya prueba basic primero, así que desaparece el error que deja cada login.
19. Grafana: quitar el grupo `editors` del `role_attribute_path` (ningún usuario lo tiene); queda `contains(groups[*], 'admins') && 'Admin' || 'Viewer'`.
20. Verificar con logins reales (requieren al usuario): ArgoCD web, ArgoCD CLI (y que renueva sin pedir login), Grimmory, SFTPGo y Grafana.

### PR 7 — kube-state-metrics con `--auth-filter`

21. Activar `--auth-filter` en kube-state-metrics para que `/metrics` exija un token con permiso (usa los `tokenreviews`/`subjectaccessreviews` que ya tiene su ClusterRole).
22. Dar a VictoriaMetrics un token con permiso de lectura de métricas de kube-state-metrics (RBAC `nonResourceURLs: [/metrics]` o el que indique upstream) y configurar el scrape con `bearer_token_file` / `authorization`. Comprobar antes cómo se scrapea hoy kube-state-metrics (job y anotaciones) y que la alerta "Pod Not Ready" y los paneles `kube_*` siguen con datos.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 PR 1: render idéntico y documentación al día
- [x] #2 PR 2: los scripts y agentes funcionan contra los Deployments
- [x] #3 PR 3: ningún Secret se inyecta donde no se lee; ningún objeto de chart sin uso en `manifests`; métricas de sealed-secrets en VictoriaMetrics
- [x] #4 PR 4: métricas nativas de Immich con `up=1`; job duplicado fuera y sus series borradas
- [x] #5 PR 5: MariaDB ya no bloquea `10.42.1.1`; crowdsec se limpia solo y la limpieza puntual está hecha
- [x] #6 PR 6: Authelia arranca sin avisos de clientes (salvo el de FacturaScripts, que va en su tarea); logins verificados
- [x] #7 PR 7: `/metrics` de kube-state-metrics exige token y VictoriaMetrics lo sigue scrapeando
- [x] #8 Nada roto: todas las Applications Synced/Healthy tras cada PR
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Las 7 PRs del plan se agruparon en 3, para poder revertir por nivel de riesgo: (A) PR 1 + PR 2 + docs, sin cambios en ejecución; (B) PRs 3–6, cambios en el clúster; (C) PR 7, kube-state-metrics.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **#460 (`e1a647c`) — helpers, scripts y docs**: render idéntico (diff de `tk export` vacío). Quitados `u.command`, `forTls`, `wide.forFile`, `tlsStore`, `u.labelApp`, los 11 locals, la entrada `jq` y el repo `stable`. AGENTS.md y README describen el patrón plantilla + envsubst en lugar del merge con jq y registran apps con `u.Environment`. Scripts y agentes usan `deploy/<app>`; probado `navidrome-clean-rated.sh --dry-run` y el `exec` a `deploy/lidarr`. **Corrección a la auditoría**: `lib/k.libsonnet` no se borra, lo importa `ksonnet-util` (`k-compat.libsonnet`) por el jpath.
- **#461 (`8f8da56`) — secretos, charts, métricas, probes y Authelia**: todos los rollouts completos (immich, mariadb, wger ×3, facturascripts, crowdsec-lapi, authelia, grafana, synapse, victoriametrics) y los Jobs `wger-provision-oidc` y `couchdb-create-user-obsidian` terminaron bien.
  - Métricas: immich `:8081` y `sealed-secrets-metrics` con `up=1`; el job `kubernetes-apiservers` desaparece y sus series se borraron con `delete_series` (HTTP 204); `kubernetes-nodes` conserva sus ~45k series.
  - MariaDB: probes `mariadb-admin ping` (readiness y startup) y `flush-hosts` hecho. `Aborted_connects` pasa de 1 cada 10 s a 5 en 11 min (los de mis propias pruebas) y 0 en los siguientes 40 s.
  - crowdsec: la autolimpieza borró 21 bouncers al arrancar (quedan 4: el activo, que hace pull tras el reinicio, y 3 del 8-dic que caerán a los 7 días); `cscli machines prune` borró 46 máquinas (quedan 63, que caerán con la autolimpieza).
  - Authelia: desaparecen los 3 avisos de `offline_access`; solo quedan el de `audience` (FacturaScripts, en su tarea) y el de `access_control` sin reglas, que es anterior.
  - Errores en Loki tras el despliegue: solo los conocidos (7 de crowdsec al arrancar; el `permission denied` del plugin elasticsearch de Grafana, que sale en cada arranque desde hace al menos 14 días).
- **#462 (`d50a69f`) — kube-state-metrics con `--auth-filter`**: sin token responde 401; con el token del ServiceAccount de VictoriaMetrics (que ya tenía `get /metrics`) devuelve las ~9.6k líneas `kube_*`. Scrapeado desde un job propio `kube-state-metrics` (así el token no se manda a todos los servicios anotados); las series conservan sus labels salvo `job`. Las 11 alertas de Grafana en `normal`/`ok` (3 dieron un error puntual durante el reinicio de VictoriaMetrics y se recuperaron solas).
- **Logins verificados (AC #6)**: ArgoCD web, ArgoCD CLI, Grimmory y Grafana bien a la primera.
- **SFTPGo, corrección (#464 → #465)**: tras #461 el login de SFTPGo falló (`invalid_client`). Causa: su cliente `oauth2` de Go prueba `client_secret_basic`, cae a `client_secret_post` si falla, y en SFTPGo 2.8 **recuerda el método que funcionó mientras vive el proceso**. El pod llevaba desde el 9-dic con `post` guardado, así que tras el cambio siguió mandando solo `post` (una única petición de token por login en Traefik) y Authelia ya solo aceptaba basic. El historial lo confirma: con 2.7.6 había un error `client_secret_basic` en cada login; con 2.8.0, uno solo por arranque. #464 volvió a `post` para recuperar el login; #465 dejó el default `client_secret_basic` y se reinició SFTPGo una vez (`rollout restart`, para vaciar esa caché). Login verificado: una sola petición de token con 200, sin errores en Authelia.
<!-- SECTION:NOTES:END -->
