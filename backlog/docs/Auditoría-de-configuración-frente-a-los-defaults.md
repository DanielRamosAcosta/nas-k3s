---
id: doc-8
title: Auditoría de configuración frente a los defaults
---
# Auditoría de configuración frente a los defaults

> Análisis del 2026-12-08, solo lectura: no se ha cambiado nada en `lib/**`. Ticket: NASKS-126 (Auditar configuración redundante con los defaults de cada app).

## Cómo se ha hecho

- Alcance: todos los servicios de `lib/**`. Se han revisado los ficheros de config, las env de los `.libsonnet` y sus `configMap.forEnv`, las rutas de montaje, los `args`/`command` y los `values` de los charts de Helm.
- 10 subagentes en paralelo, uno por grupo de servicios. Cada default se ha comprobado **para la versión exacta de `lib/versions.json`** (en Helm, la versión de `chartfile.yaml`) y lleva su fuente:
  - el código upstream en el tag correspondiente, consultado con `gh api …?ref=<tag>`;
  - la config de la imagen, sacada con `skopeo inspect --config`;
  - el `values.yaml` del chart vendorizado;
  - Context7, o Loki cuando la propia app lo registra.
  - Si un default no tiene fuente, se marca "sin fuente" y nunca se clasifica como A.
- En Helm, cada A y cada C se ha verificado renderizando el chart con y sin el valor (fuera del repo): el resultado era idéntico.
- No se han leído secretos: de los `*.secrets.json` y SealedSecrets solo se miraron los nombres de las claves.

**Categorías:** **A** redundante (igual al default) · **B** adaptable (desaparece si cambiamos algo nuestro; se indica el riesgo) · **C** muerta (esta versión no la lee, está deprecada o no tiene efecto) · **D** necesaria (solo se listan las dudosas).
⚠ = depende de la tarea "Reorganizar el almacenamiento de data y cold-data" (rutas `/data/arr/*` y `/cold-data/*`).

## Resumen por servicio

| Grupo | Servicio | A | B | C | Lo más relevante |
|---|---|---|---|---|---|
| arr | lidarr / prowlarr / radarr / sonarr | 2 c/u | 0 | 0 | `PUID=1000`, `UMASK=002` ya en la imagen hotio |
| arr | slskd | 1 | 1 ⚠ | 0 | bloque `directories`; `debug: true` (D dudoso) |
| arr | deluge | 0 | 0 | 0 | `DELUGE_LOGLEVEL` solo es redundante para el daemon, no para la web |
| arr | jdownloader | 3 | 0 | 0 | `USER_ID`, `DISPLAY_WIDTH/HEIGHT` |
| red/sistema | laliga-proxy | 10 | 0 | 0 | solo hacen falta 2 variables, pero el default de `UPSTREAM` lleva la dirección de gluetun escrita en el código |
| red/sistema | norznab · gluetun · tor-proxy | 1 · 1 · 0 | 0 | 1 · 0 · 1 | `DON_TORRENT_USE_ONION`, `VPN_TYPE`; tor-proxy en `latest` |
| red/sistema | cloudflare · smtp-relay · generic-device-plugin | 0 | 0 | 0 | sin hallazgos |
| auth | authelia | 15 | 1 | 0 | ~100 líneas de defaults en los 11 clientes OIDC |
| comms | synapse | 2 | 3 | 4 | `data_directory`, `msc3202_device_masquerading`, `form_secret` sin efecto |
| comms | mautrix-whatsapp | 9 | 0 | 2 | registration montado que no se lee; corre como root |
| business | facturascripts · wger | 1 · 10 | 1 · 0 | 0 · 2 | wger: `SIGNING_KEY`/`WGER_INSTANCE` no se leen |
| games | mc-router · minecraft · exporter · backup · squaremap | 0·2·1·2·3 | 1·0·0·3·0 | 0·0·0·1·0 | `RESTIC_HOSTNAME`→`RESTIC_HOST` |
| databases | couchdb · couchdb-exporter | 1 · 1 | 0 | 2 · 0 | `require_valid_user` no se lee en 3.5.3 |
| databases | mariadb(+exp) · postgres(+exp) · valkey(+exp) | 2 · 4 · 0 | 2 · 0 · 0 | 0 | `successfulJobsHistoryLimit(3)` = default k8s |
| media | immich (+ML) | 7 | 1 | 0 | `mlConfigEnv` entero sobra |
| media | invidious · companion · immich-exporter | 0 | 0 | 0 | sin hallazgos |
| media | jellyfin · navidrome | 0 · 0 | 0 | 2 · 2 | navidrome: `ND_SPOTIFY_*` eliminadas upstream (lo avisa en el log) |
| media | beets · grimmory · seerr · sftpgo | 14 · 3 · 3 · 2 | 3 · 3 ⚠ · 0 · 1 ⚠ | 2 · 0 · 0 · 1 | beets: 14 claves por defecto |
| monitoring | grafana · loki · promtail · victoriametrics | 6 · 3 · 4 · 2 | 1 · 1 · 2 · 0 | 2 · 3 · 0 · 0 | `retention_period` de Loki no hace nada |
| monitoring | node · blackbox · scraparr · nut · ksm · smartctl | 3 · 1 · 1 · 0 · 0 · 0 | 1 · 0 · 0 · 0 · 0 · 0 | 0 | ksm: ClusterRole desactualizado (ver abajo) |
| helm | traefik · crowdsec · reloader · argocd · sealed-secrets | 14 · 9 · 1 · 2 · 1 | 1 · 0 · 1 · 1 · 1 | 2 · 3 · 0 · 1 · 0 | crowdsec: `MAXMIND_*` y su SealedSecret no los lee nadie |

## Problemas reales que han salido (no son de defaults)

No son "configuración que sobra", pero cambian el comportamiento o están rotos. Los pongo aparte para decidirlos uno a uno:

1. **kube-state-metrics: el ClusterRole es una copia antigua del de upstream.** Le faltan `endpointslices`, `Mutating`/`ValidatingAdmissionPolicy`(+bindings) e `ingressclasses`, que en v2.20.0 están activos por defecto. Loki muestra errores `forbidden` constantes y esas métricas no se recogen. Arreglo: alinearlo con `examples/standard/cluster-role.yaml@v2.20.0`.
2. **Loki: no hay retención.** `retention_period: 168h` no hace nada sin `compactor.retention_enabled: true`, y hay logs desde el 2026-10-01. **Decisión tuya:** activar la retención (se borra todo lo que tenga más de 7 días) o quitar la línea y asumir retención infinita.
3. **wger: puede que la autenticación JWT no funcione.** wger 2.7 no lee `SIGNING_KEY`; firma con `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY`, que no tenemos definidas, y en ese caso avisa de que JWT no funcionará (podría afectar a la app móvil). Hay que confirmarlo en Loki. Además, `NUMBER_OF_PROXIES=1` coincide con el default, pero hay dos saltos (Traefik y el nginx sidecar), así que probablemente debería ser `2`.
4. **Argo CD: las notificaciones salen con `argocdUrl: https://argocd.example.com`.** Se arregla con `global.domain: argocd.danielramos.me`, que además deja sobrante `configs.cm.url` (B).
5. **mautrix-whatsapp:**
   - nuestro `command` se salta el `su-exec` de la imagen, así que el bridge corre como **root** en vez de con el uid 1337, lo que choca con la regla `runAsUser` de AGENTS.md;
   - hay **dos copias del registration** (la plantilla y `matrix-registration-sealed-secret`) que pueden divergir, y el comentario que la llama "single source of truth" es falso.
6. **grimmory:** nuestro `DATABASE_URL` completo pierde los parámetros de zona horaria de upstream (`connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true`).
7. **Modos debug activos en producción:** `sftpgo oidc.debug: true`, `authelia log.level: debug` y `slskd debug: true`. Hay que confirmar si alguno es intencionado.
8. **Promtail 3.6 está en fin de vida desde el 2026-03-02.** Conviene migrar a Alloy antes de pulir su config. El cambio de rutas `/host/var/log` queda para esa migración, porque relee todos los logs.
9. **Versiones sin fijar:** tor-proxy usa `latest` y `GF_INSTALL_PLUGINS` (obsoleta en Grafana 13; su sustituta es `GF_PLUGINS_PREINSTALL_SYNC`) no fija la versión del plugin.
10. **Navidrome tiene una biblioteca fantasma vacía.** La biblioteca 1 apunta a `/music`, que no montamos. Se limpia desde la interfaz, no desde el repo; montar `/music` duplicaría todo.

## Lista priorizada de PRs

Una PR pequeña por línea. Dentro de cada bloque, las de menos riesgo y más limpieza van primero. Ninguna se ha aplicado.

### 1. A: borrado sin riesgo (render idéntico o default documentado)

1. **traefik:** quitar los 14 valores por defecto (bloques `metrics`, `ports.metrics`, `ports.websecure`, `ingressClass`, `providers.kubernetesIngress`, etc.). `lib/system/traefik/traefik.libsonnet`. *Render idéntico.*
2. **crowdsec + reloader + argocd + sealed-secrets:**
   - crowdsec: quitar `tls`, `lapi.replicas`, `lapi.metrics` y `agent.persistentVolume.config`;
   - reloader: quitar `watchGlobally`;
   - argocd: quitar `externalRedis.port` y `configs.rbac.scopes`;
   - sealed-secrets: quitar `--controller-namespace` en `scripts/encrypt-secret.sh`.

   *Render idéntico.*
3. **authelia:** quitar los defaults de los 11 clientes OIDC (unas 100 líneas), las 3 plantillas `{{ env … }}` (Authelia ya lee `AUTHELIA_*`) y `disabled: false` de `users_database.yml`. *Hay que vigilar si aparece un aviso de deprecación tras el cambio.*
4. **beets:** quitar las 14 claves por defecto (`fetchart` y `scrub` enteros, `import.*`, `web.port`…). `lib/media/beets/beets.config.json`.
5. **laliga-proxy:** dejar el ConfigMap con solo `LALIGA_PROXY_HAYAHORA_ISPS`/`_NETWORKS`. *Ojo: el default de `UPSTREAM` lleva escrita la dirección de gluetun en la imagen; si se quita, la dependencia deja de verse en este repo. Recomiendo mantener `UPSTREAM` explícito.*
6. **Servarr + jdownloader + slskd:** quitar `PUID`/`UMASK` (×4 hotio), `USER_ID`/`DISPLAY_*` y `SLSKD_REMOTE_CONFIGURATION`.
7. **monitoring:**
   - grafana: 4 env y 2 claves de datasources;
   - loki: `http_listen_port` y `query_range`;
   - promtail: `timeout`, `target_config`, `action: replace` y `runAsUser: 0`;
   - victoriametrics: `-storageDataPath` y 9 `action: replace`;
   - node-exporter: 3 `--collector.*`;
   - blackbox: `fail_if_not_ssl`.
8. **immich:**
   - quitar `oauth.autoRegister`, `machineLearning.enabled`, `smtp.transport.port`, `REDIS_DBINDEX` e `IMMICH_PORT`;
   - borrar `mlConfigEnv` entero.
9. **mautrix-whatsapp + synapse:**
   - mautrix: 9 claves por defecto y `-c /data/config.yaml`;
   - synapse: `discover: true` y `bind_addresses` del listener de métricas.
10. **databases:**
    - couchdb: `max_http_request_size`;
    - couchdb-exporter: `TELEMETRY_ADDRESS`, cuyo comentario además es incorrecto;
    - mariadb-exporter: `defaultMode: 0644`;
    - postgres: `successfulJobsHistoryLimit(3)` ×3.
11. **business/games:**
    - wger: 7 env, `withWorkingDir` y `proxy_http_version`; *excepto `NUMBER_OF_PROXIES` (ver problema 3)*;
    - facturascripts: `FS_DB_TYPE_CHECK`;
    - minecraft: `RCON_PORT`/`ONLINE_MODE`;
    - exporter: `:25565`;
    - backup: `SRC_DIR`/`RCON_PORT`;
    - squaremap: 3 directivas nginx.
12. **media pequeños:**
    - seerr: `DB_PORT`, `DB_NAME` y `runAsUser/Group`;
    - sftpgo: los 2 `port` (*hay que verificar que sigue escuchando en 8080*);
    - gluetun: `VPN_TYPE`;
    - norznab: `DON_TORRENT_USE_ONION`.

Opcionales o cosméticas: los `-p`/`-P` de los scripts de create-user (cambian el ConfigMap, pero no relanzan los Jobs), `master: true` y los comentarios "v0.20.1" de postgres-exporter, y `LIDARR_DETAILED` de scraparr (quizá convenga dejarlo fijado a propósito).

### 2. C: opciones muertas

1. **crowdsec:** borrar `MAXMIND_ACCOUNT_ID`/`MAXMIND_LICENCE_KEY`, el SealedSecret `crowdsec-maxmind-sealed-secret` con sus claves, y `agent.persistentVolume.data`, que no es una clave del chart. *ArgoCD podará el Secret.*
2. **navidrome:** quitar `ND_SPOTIFY_ID`/`ND_SPOTIFY_SECRET` de `navidrome.secrets.json`. *Confirmado: la app avisa en el log de que las ignora.*
3. **synapse:** borrar `data_directory`, `msc3202_device_masquerading` y `form_secret_path`, y también el emptyDir `/data` si se confirma que está vacío.
4. **couchdb:** borrar `[chttpd_auth] require_valid_user` (no se lee en 3.5.3) y `[httpd] enable_cors` (lo tapa el de `[chttpd]`).
5. **mautrix-whatsapp:** quitar `-r`, el montaje del registration, su ConfigMap y su `envsubst`. *Antes hay que decidir cuál es la fuente única del registration (problema 5).*
6. **grafana / loki:**
   - grafana: quitar `maxLines` del datasource de VictoriaMetrics y renombrar `GF_INSTALL_PLUGINS` → `GF_PLUGINS_PREINSTALL_SYNC`;
   - loki: quitar `fsGroup` (el volumen es hostPath) y los bloques comentados. *Antes hay que comprobar que el directorio del host pertenece al uid 10001.*
   - loki: `retention_period` queda **pendiente de decisión** (problema 2).
7. **argocd + traefik:** quitar `redisSecretInit` y el `readTimeout` del entrypoint `web`.
8. **wger + minecraft-backup:**
   - wger: quitar `WGER_INSTANCE` y la clave `SIGNING_KEY` (hay que generar las claves JWT en otra tarea, ver problema 3);
   - minecraft-backup: renombrar `RESTIC_HOSTNAME` → `RESTIC_HOST`.
9. **beets / sftpgo / tor-proxy:**
   - no emitir `$schema` en los configs renderizados;
   - beets: quitar `convert.ffmpeg`;
   - tor-proxy: corregir el comentario obsoleto.
10. **jellyfin:** quitar `supplementalGroups [303,26]` y `fsGroup 1000`. Probablemente no tienen efecto porque el pod corre como root, pero hay que **verificar que la transcodificación por hardware sigue funcionando**.

### 3. B: las que merecen la pena (por orden de valor/riesgo)

1. **argocd `global.domain`** en lugar de `configs.cm.url`. *Riesgo bajo: solo cambian ConfigMaps. Arregla el `argocdUrl` (problema 4).*
2. **immich `machineLearning.urls`**: el default `http://immich-machine-learning:3003` ya resuelve dentro de `media`, así que se puede quitar el bloque `machineLearning` entero junto con la A. *Riesgo bajo: si falla, se pierde el ML hasta revertir.*
3. **minecraft-backup `args: ['now']`**: permite quitar `BACKUP_INTERVAL` e `INITIAL_DELAY`. *Riesgo bajo.*
4. **grafana**: montar los datasources en `/etc/grafana/provisioning/datasources` y quitar `GF_PATHS_PROVISIONING`. *Los datasources no fijan `uid`, así que conservan el de la base de datos (el MCP usa `P8E80F9AEF21F6940`).*
5. **grimmory**: cambiar `DATABASE_URL` por `DATABASE_HOST` + `DATABASE_NAME`, lo que recupera los parámetros de zona horaria (problema 6). *Hay que probar los timestamps.*
6. **beets**: montar `/data/beets/data` en `/config` y renombrar `musiclibrary.blb` → `library.db`. *Requiere un paso manual en el NAS con el pod parado.*
7. **mc-router**: quitar `runAsUser: 1000` y usar el uid 65532 de la imagen. *Riesgo bajo.*
8. **node-exporter**: dejar solo `/`→`/host` + `--path.rootfs` (el patrón oficial). *Hay que comparar las series `node_*` antes y después.*

**No recomendadas o aplazadas:**
- Por depender de la reorganización del almacenamiento ⚠:
  - **slskd:** el bloque `directories` (antes hay que mirar si su base de datos guarda rutas);
  - **grimmory:** `USER_ID`/`GROUP_ID`;
  - **sftpgo:** ~~quitar el `runAsUser: 0`~~ → **incorrecto**: root es necesario (ver la fila de sftpgo); en su lugar se recortaron las capacidades.
- **Immich:** mover `upload`, porque reescribe las rutas de todos los assets en Postgres.
- **Synapse:** `media_store_path` (frágil) y el volumen projected (poco valor).
- **mariadb:** quitar `PUID`/`PGID`, porque implica re-chownear los datos de la base de datos.
- **Loki:** cambiar `grpc_listen_port`.
- **Promtail:** los dos B, mejor dentro de la migración a Alloy.
- **reloader:** `autoReloadAll`, porque afectaría a workloads de k3s.
- **sealed-secrets:** `fullnameOverride`, porque deja una ventana sin controller.
- **traefik:** quitar `persistence`, por el riesgo de que se vuelva a emitir el certificado.

---

# Detalle por servicio

Lo que sigue son las secciones de cada subagente, sin editar: tablas con opción, valor actual, default con su fuente, categoría y riesgo, más sus propias PRs sugeridas.


## Servarr y descargadores

Fuentes comunes:
- hotio: `skopeo inspect --config docker://ghcr.io/hotio/<app>:<tag>` → `ENV PUID=1000 PGID=1000 UMASK=002 TZ=Etc/UTC`, `VOLUME /config`.
- Servarr `*__LOG__CONSOLEFORMAT`: default `Standard` (`ConfigFileProvider.cs` en Sonarr `v4.0.20.3014`, `GetValueEnum("ConsoleLogFormat", ConsoleLogFormat.Standard)`), así que `Clef` es necesario (D, no se lista).
- `TZ` (vía `u.envVars.tz()`): todas las imágenes traen `Etc/UTC` o nada, así que es necesario (D, no se lista).

### lidarr (`ghcr.io/hotio/lidarr:release-3.1.6.5079`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `PUID` | `1000` | `1000` (image ENV, skopeo) | A | Ninguno. |
| env `UMASK` | `002` | `002` (image ENV, skopeo) | A | Ninguno. |
| env `PGID` | `100` | `1000` (image ENV) | D | Se queda: los ficheros de la librería son del grupo `users` (100). |

### prowlarr (`ghcr.io/hotio/prowlarr:release-2.7.0.5723`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `PUID` | `1000` | `1000` (image ENV, skopeo) | A | Ninguno. |
| env `UMASK` | `002` | `002` (image ENV, skopeo) | A | Ninguno. |
| env `PGID` | `100` | `1000` (image ENV) | D | Se queda (coherencia con el resto del stack). |

El init container copia la definición a `/config/Definitions/Custom`, que ya es la ruta estándar de Prowlarr para definiciones custom, así que no hay nada que adaptar.

### radarr (`ghcr.io/hotio/radarr:release-7.0.3.10918`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `PUID` | `1000` | `1000` (image ENV, skopeo) | A | Ninguno. |
| env `UMASK` | `002` | `002` (image ENV, skopeo) | A | Ninguno. |
| env `PGID` | `100` | `1000` (image ENV) | D | Se queda. |

### sonarr (`ghcr.io/hotio/sonarr:release-4.0.20.3014`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `PUID` | `1000` | `1000` (image ENV, skopeo) | A | Ninguno. |
| env `UMASK` | `002` | `002` (image ENV, skopeo) | A | Ninguno. |
| env `PGID` | `100` | `1000` (image ENV) | D | Se queda. |

Para los 4 Servarr, el montaje de `/data` (no `/downloads` + `/tv`…) es la convención de hotio/TRaSH, así que es correcto y no es adaptable. Las root folders y los remote path mappings viven en la SQLite, así que no hay que tocarlo.

### slskd (`slskd/slskd:0.26.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `SLSKD_REMOTE_CONFIGURATION` | `false` | `false` ([Options.cs@0.26.2](https://github.com/slskd/slskd/blob/0.26.2/src/slskd/Core/Options.cs) `RemoteConfiguration { get; init; } = false`) | A | Ninguno. |
| `slskd.yml` `directories.downloads` / `directories.incomplete` + montajes `/downloads`, `/incomplete` | `/downloads`, `/incomplete` | `<APP_DIR>/downloads`, `<APP_DIR>/incomplete` = `/app/downloads`, `/app/incomplete` (`Program.cs@0.26.2` L421-422; image ENV `SLSKD_APP_DIR=/app`) | B | ⚠ depende de Reorganizar el almacenamiento. Habría que montar los hostPath de cold-data en `/app/downloads` y `/app/incomplete` (montajes anidados dentro del hostPath `/data/arr/slskd`, que kubernetes admite). La ruta del host no cambia, así que Lidarr/beets no se ven afectados. Ojo: slskd ya crea `/app/downloads` e `/app/incomplete` vacíos en el SSD al arrancar (`VerifyDirectory(..., createIfMissing: true)`), y quedarían tapados por los montajes. Posibles rutas locales en el historial de transferencias de la DB de slskd (sin verificar). |
| `slskd.yml` `debug` | `true` | `false` (`Debug = Debugger.IsAttached`, Options.cs@0.26.2) | D (dudoso) | No es un default. Parece un resto de troubleshooting y hace los logs muy verbosos. Si se quita junto al bloque `directories`, `slskd.config.json`/`configFile` desaparecen por completo (slskd regenera `/app/slskd.yml` desde el ejemplo si no existe, `Program.cs` `RecreateConfigurationFileIfMissing`). |
| containerPorts `5030`/`5031`/`50300` | igual | `5030`/`5031`/`50300` (Options.cs + image ENV `SLSKD_HTTP_PORT` etc.) | D | Coinciden con el default, pero Kubernetes necesita declararlos para `serviceFor`. HTTPS está activo por defecto (`Https.Disabled = false`). Si no se usa el puerto 5031, se podría desactivar, pero eso no sería un default. |

### deluge (`docker.io/linuxserver/deluge:2.2.0`, build `2.2.0-ls389`, rev `74f18f7`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `DELUGE_LOGLEVEL` | `info` | `info` para deluged y `warning` para deluge-web (`svc-deluged/run`, `svc-deluge-web/run` @74f18f7) | D (dudoso) | Casi redundante: si se quita, deluged no cambia, pero deluge-web pasa de info a warning. Solo se puede quitar si aceptamos menos logs de la web UI. |
| env `PUID`/`PGID`/`UMASK` | `1000`/`100`/`002` | `911`/`911` (baseimage-alpine 3.23 `init-adduser/run`), umask 022 del sistema (`with-contenv.v1` solo aplica `UMASK` si existe) | D | Necesarios. |

Montaje `/data` frente a `/downloads` (convención del README de lsio): `defaults/core.conf` (`download_location: /downloads`) solo se copia en el primer arranque, y la ruta real vive en `/config/core.conf` y en los download clients de los arr, así que adaptarse no eliminaría ninguna opción del repo. No es un hallazgo. deluge-exporter (`ngosang/deluge-exporter:1.0.2`): `DELUGE_URL` y `DELUGE_PASSWORD` son obligatorias (`deluge-exporter.py@1.0.2`) y el puerto 8011 es el default. Sin hallazgos.

### jdownloader (`docker.io/jlesage/jdownloader-2:v26.11.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `USER_ID` | `1000` | `1000` (image ENV, skopeo) | A | Ninguno. |
| env `DISPLAY_WIDTH` | `1920` | `1920` (image ENV, skopeo) | A | Ninguno. |
| env `DISPLAY_HEIGHT` | `1080` | `1080` (image ENV, skopeo) | A | Ninguno. |
| env `GROUP_ID` | `100` | `1000` (image ENV) | D | Se queda. |
| env `KEEP_APP_RUNNING` | `1` | `0` (image ENV) | D | Se queda: es una elección deliberada. |

Los montajes `/config` y `/output` ya son los `VOLUME` de la imagen (default). El puerto 3129 (MyJD directo) está en `EXPOSE`.

#### PRs sugeridas
- [A] Quitar `PUID: '1000'` y `UMASK: '002'` de los 4 Servarr hotio: `lib/arr/{lidarr,prowlarr,radarr,sonarr}/*.libsonnet`.
- [A] Quitar `USER_ID`, `DISPLAY_WIDTH` y `DISPLAY_HEIGHT` de jdownloader: `lib/arr/jdownloader/jdownloader.libsonnet`.
- [A] Quitar `SLSKD_REMOTE_CONFIGURATION: 'false'`: `lib/arr/slskd/slskd.libsonnet`.
- [D?] Decidir si `debug: true` de slskd sigue haciendo falta. Si no, quitarlo: `lib/arr/slskd/slskd.config.json`.
- [B] ⚠ depende de Reorganizar el almacenamiento: montar downloads/incomplete de slskd en `/app/downloads` y `/app/incomplete` y borrar el bloque `directories`. Junto con lo anterior, permitiría borrar `slskd.config.json`, `slskd.config.schema.json`, `configFile` y el montaje `fromFile`: `lib/arr/slskd/*`.

## Red y sistema

### laliga-proxy (`ghcr.io/danielramosacosta/laliga-proxy:main-5023803`)
Imagen propia; defaults leídos del código en `DanielRamosAcosta/laliga-proxy@5023803` (`src/config.rs`, `src/main.rs`).

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `LALIGA_PROXY_LISTEN` | `0.0.0.0:8888` | `0.0.0.0:8888` (`src/config.rs`: `var("LALIGA_PROXY_LISTEN", "0.0.0.0:8888")`) | A | Ninguno. El comentario "point the *arr at …:8888" puede moverse junto al `containerPort`. |
| `LALIGA_PROXY_HEALTH_LISTEN` | `0.0.0.0:9090` | `0.0.0.0:9090` (`src/config.rs`) | A | Ninguno. |
| `LALIGA_PROXY_UPSTREAM` | `gluetun.system.svc.cluster.local:8888` | igual (`src/config.rs`, default hardcodeado a nuestro gluetun) | A | Ninguno hoy; el default está acoplado a nuestro clúster. Si se prefiere que la dependencia con gluetun quede explícita en el repo de infra, mantenerlo (decisión de estilo). |
| `LALIGA_PROXY_POLL_INTERVAL` | `30` | `30` (`src/config.rs`) | A | Ninguno. |
| `LALIGA_PROXY_BLOCK_THRESHOLD` | `0.5` | `0.5` (`src/config.rs`) | A | Ninguno. |
| `LALIGA_PROXY_BLOCK_CONFIRM` | `1` | `1` (`src/config.rs`) | A | Ninguno. Se pierde el comentario de la histéresis ("rápido a VPN, lento de vuelta"); ese comportamiento ya es el default de la app. |
| `LALIGA_PROXY_UNBLOCK_CONFIRM` | `3` | `3` (`src/config.rs`) | A | Igual que arriba. |
| `LALIGA_PROXY_FAIL_MODE` | `keep` | `keep` (`src/config.rs`) | A | Ninguno. |
| `LALIGA_PROXY_LOG_FORMAT` | `json` | `json` (`src/config.rs`) | A | Ninguno. |
| `LALIGA_PROXY_LOG_LEVEL` | `info` | `info` (`src/main.rs`: LALIGA_PROXY_LOG_LEVEL → RUST_LOG → `"info"`; el pod no define `RUST_LOG`) | A | Ninguno. |

Se quedan (D): `LALIGA_PROXY_HAYAHORA_ISPS`, `LALIGA_PROXY_HAYAHORA_NETWORKS` (por defecto vacíos, es decir, sin filtro). Nota: como la imagen es nuestra, una versión futura podría cambiar los defaults sin avisar; es el contrapeso de dejar el ConfigMap con solo 2 claves.

### norznab (`ghcr.io/danielramosacosta/norznab:main-8f2d0ee`)
Imagen propia; defaults leídos de `DanielRamosAcosta/norznab@8f2d0ee` (`src/infrastructure/config.ts`, `container.ts`, `hono/serve.ts`).

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `DON_TORRENT_USE_ONION` | `false` | `false` (`config.ts`: `boolFromEnvDefaultFalse`) | A (y C) | Ninguno. Además no tiene efecto mientras `DON_TORRENT_USE_TOR=true`: en `container.ts` la rama `USE_TOR` se evalúa antes que `USE_ONION`. |
| `REQUEST_TIMEOUT_MS` | `120000` | `30000` (`config.ts`) | D (dudoso) | Es distinto del default, así que no es redundante. Se mantiene porque Tor es lento; solo hay que confirmar que los 120 s siguen haciendo falta. |

Se quedan (D): `DON_TORRENT_BASE_URL` y `MARCIANO_TORRENT_BASE_URL` (obligatorias, sin default), `DON_TORRENT_USE_TOR` y `DON_TORRENT_TOR_PROXY` (por defecto `false` y `""`). El puerto 3000 está fijo en el código (`hono/serve.ts`), así que el `containerPort`/probe 3000 es necesario.

### tor-proxy (`docker.io/osminogin/tor-simple:latest`)
Imagen: Tor 0.4.9.18 (label `org.label-schema.version`, skopeo). El `torrc` de la imagen es `SocksPort 0.0.0.0:9050` + `torrc.sample` (historial de capas, skopeo). Nuestro ConfigMap lo **sustituye entero** vía subPath.

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `HTTPTunnelPort 0.0.0.0:8118` | `0.0.0.0:8118` | `0`, desactivado (tor(1), `doc/man/tor.1.txt` en gitlab.torproject.org main) | D | Hace falta: norznab usa HTTP CONNECT (undici ProxyAgent). |
| `SocksPort 0` | `0` | `9050` en Tor (tor(1)); la imagen lo pone en `0.0.0.0:9050` | D (dudoso) | Si se quita, Tor abriría SOCKS en 127.0.0.1:9050 dentro del pod (el valor por defecto de Tor, que solo escucha en local, porque nuestro torrc sustituye al de la imagen). El riesgo es bajo, pero cambia el comportamiento. Mantener. |
| Comentario `# Tor configuration for norznab .onion access` | — | — | C (texto) | Está obsoleto: norznab ya no usa .onion (`DON_TORRENT_USE_ONION=false`, sale por exit node de clearnet). No es config, pero conviene corregirlo. |

Nota fuera de alcance: la versión es `latest` (no reproducible; el `skopeo inspect` de hoy muestra una build del 2026-12-05).

### gluetun (`ghcr.io/qdm12/gluetun:v3.41.3`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `VPN_TYPE` | `openvpn` | `openvpn` (`Dockerfile@v3.41.3`, `ENV VPN_TYPE=openvpn`) | A | Ninguno. |

Se quedan (D): `VPN_SERVICE_PROVIDER` (default `pia`, Dockerfile / `settings/provider.go`), `FREE_ONLY` (default vacío, es decir, false), `HTTPPROXY` (default vacío, es decir, off; `Dockerfile` L187). `HTTPPROXY_LISTENING_ADDRESS` ya no se define y su default es `:8888` (Dockerfile L189), así que el puerto 8888 coincide.

### cloudflare (`docker.io/favonia/cloudflare-ddns:1.18.0`)
Sin hallazgos. Revisado `README.markdown@v1.18.0`: `DOMAINS` es obligatorio, `PROXIED` tiene default `false` (L188) y lo ponemos a `true` (D), y `CLOUDFLARE_API_TOKEN` es el nombre vigente (no el deprecado `CF_API_TOKEN`). No hay montajes, args ni probes.

### smtp-relay (`boky/postfix:v5.2.1`)
Defaults de la imagen leídos de `bokysan/docker-postfix@v5.2.1` (`image_root/scripts/functions.sh`, `healthcheck.sh`) + `skopeo inspect` (EXPOSE 587, VOLUME `/var/spool/postfix`).

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `POSTFIX_myhostname` | `smtp-relay` | `$HOSTNAME`, es decir, el nombre del pod (`smtp-relay-<hash>-<id>`) (`functions.sh` `postfix_set_hostname`) | D (dudoso) | Es distinto del default. Si se quita, el HELO hacia Mailgun y las cabeceras `Received` llevarían el nombre del pod, que cambia en cada rollout. Funcionalmente sería inocuo, pero mantenerlo da estabilidad. |
| `POSTFIX_message_size_limit` | `26214400` | imagen: `0`, ilimitado (`functions.sh` `postfix_restrict_message_size`) | D | No es redundante: limita a 25 MiB (el límite de Mailgun). |
| `POSTFIX_smtp_tls_security_level` | `encrypt` | imagen: `may` (`functions.sh` `postfix_set_relay_tls_level`) | D | Más estricto que el default. Mantener. |
| `LOG_FORMAT` | `json` | `plain` (`functions.sh` `rsyslog_log_format`) | D | Necesario para Loki. |
| Puerto 587, montaje `/var/spool/postfix`, probe `/scripts/healthcheck.sh` | — | EXPOSE 587 y VOLUME `/var/spool/postfix` (skopeo); healthcheck propio de la imagen sobre 127.0.0.1:587 | D | Coinciden con la imagen; no hay overrides que eliminar. |

`RELAYHOST`, `RELAYHOST_USERNAME` y `ALLOWED_SENDER_DOMAINS` son obligatorios (`functions.sh` L672 y L837). Clientes externos (authelia, wger, grafana, immich) apuntan a `smtp-relay.system.svc.cluster.local:587`, que es el puerto por defecto de la imagen, así que no hay nada que adaptar.

### generic-device-plugin (`ghcr.io/squat/generic-device-plugin:382f3461ae87b65c8a821ae65feccf346bbad792`)
Sin hallazgos. Revisado `main.go` y `deviceplugin/generic.go`/`path.go` en ese commit. `--plugin-directory` tiene default `v1beta1.DevicePluginPath` (`/var/lib/kubelet/device-plugins`) y nuestro montaje coincide, así que no hay ningún flag que quitar. En `--device` solo ponemos `name`, `groups[].count` y `paths[].path`. Defaults: `count` 1 (ponemos 10, D), `type` Device y `permissions` `mrw` (no los ponemos), `mountPath` = `path` (no lo ponemos). Los montajes `/dev` y device-plugins coinciden con `manifests/generic-device-plugin.yaml` upstream.

#### PRs sugeridas
- [A] laliga-proxy: reducir el ConfigMap a `LALIGA_PROXY_HAYAHORA_ISPS` + `LALIGA_PROXY_HAYAHORA_NETWORKS` (quitar 10 variables con el valor por defecto). Fichero: `lib/arr/laliga-proxy/laliga-proxy.libsonnet`.
- [A/C] norznab: quitar `DON_TORRENT_USE_ONION: 'false'`. Fichero: `lib/arr/norznab/norznab.libsonnet`.
- [A] gluetun: quitar `VPN_TYPE: 'openvpn'`. Fichero: `lib/system/gluetun/gluetun.libsonnet`.
- [C] tor-proxy: corregir el comentario obsoleto ".onion access" del torrc (y, fuera de alcance, fijar una versión en vez de `latest`). Ficheros: `lib/arr/tor-proxy/tor-proxy.libsonnet` (y `lib/versions.json`).

## Autenticación y comunicaciones

Fuentes descargadas en `scratchpad/defaults-audit/src/` (código upstream en el tag exacto vía `gh api ...?ref=<tag>` + `skopeo inspect --config`).

### authelia (`ghcr.io/authelia/authelia:4.39.28`)

Fuentes: `internal/configuration/schema/*.go` y `internal/configuration/validator/identity_providers.go` @ `v4.39.28` (abreviado `schema/` y `validator/idp.go`).

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `identity_providers.oidc.clients[].public` (9 clientes confidenciales) | `false` | `false` (`schema/identity_providers.go` L173 `jsonschema:"default=false"`) | A | Ninguno. 9 líneas. |
| `clients[].authorization_policy` (los 11) | `two_factor` | `two_factor` (`schema/identity_providers.go` L274 `DefaultOpenIDConnectClientConfiguration.AuthorizationPolicy: policyTwoFactor`) | A | Ninguno. 11 líneas. |
| `clients[].require_pkce: false` + `pkce_challenge_method: ''` (immich, sftpgo, argocd, synapse, wger) | `false` / `''` | bool cero = `false`; `''` aceptado sin rellenar (`validator/idp.go` L716-718, no hay asignación de default) | A | Ninguno. 10 líneas. |
| `clients[].require_pkce: true` en clientes **públicos** (grimmory, argocd-cli) | `true` | `enforce_pkce: public_clients_only` (`schema/identity_providers.go` L262; aplicado en `validator/idp.go` L569-570) ya obliga PKCE a los públicos | A | Equivalente funcional, no literal. Mantener `pkce_challenge_method: S256` (eso sí restringe). |
| `clients[].response_types` (los 11) | `[code]` | `["code"]` (`schema/identity_providers.go` L276) | A | Ninguno. 22 líneas. |
| `clients[].grant_types` (immich, sftpgo, grafana, jellyfin, facturascripts, synapse, argocd-cli, seerr, wger) | `[authorization_code]` | Derivado de `response_types: code` → `[authorization_code]` (`validator/idp.go` L1213-1219) | A | Los que añaden `refresh_token` (grimmory, argocd) son D. |
| `clients[].access_token_signed_response_alg` (10, todos menos facturascripts) | `none` | `none` (`schema/identity_providers.go` L280) | A | FacturaScripts usa `RS256` → D. |
| `clients[].userinfo_signed_response_alg` (10, todos menos facturascripts) | `none` | `none` (`schema/identity_providers.go` L281) | A | Ídem. |
| `clients[].token_endpoint_auth_method` en grafana, argocd, facturascripts, synapse | `client_secret_basic` | Confidencial → `client_secret_basic` (`validator/idp.go` L1346-1351) | A | Synapse usa también su default `client_auth_method: client_secret_basic`, siguen casando. |
| `clients[].token_endpoint_auth_method` en grimmory, argocd-cli | `none` | Público → `none` (`validator/idp.go` L1347-1348) | A | Ninguno. |
| `clients[].token_endpoint_auth_method: client_secret_post` (immich, sftpgo, jellyfin, seerr, wger) | `client_secret_post` | `client_secret_basic` | D | Lo exige el cliente. |
| `clients[].consent_mode` (los 11) | `implicit` | `auto` → `explicit` si no hay `consent_pre_configured_duration` (`validator/idp.go` L959-970) | D | Necesario. |
| `clients[].scopes` grafana | `[openid, profile, email, groups]` | `["openid","groups","profile","email"]` (`schema/identity_providers.go` L275) | D | Mismo conjunto, distinto orden → no cuenta como redundante según las reglas; probablemente se pueda quitar (verificar que el orden no importa). |
| `identity_providers.oidc.jwks[].algorithm` | `RS256` | Se infiere de la clave RSA → `RS256` (`validator/util.go` L139-144; `validator/idp.go` L462-463) | A | Ninguno. |
| `identity_providers.oidc.jwks[].key_id` | `main` | Thumbprint calculado de la clave (`validator/idp.go` L406-408 `jwkCalculateKID`) | B | Si se quita cambia el `kid` publicado en el JWKS y el de los tokens nuevos. Los clientes (immich, grafana, argocd, jellyfin, synapse...) vuelven a pedir el JWKS cuando ven un `kid` desconocido; lo normal es que no rompa, pero hay que reiniciar Authelia y vigilar los logins. Ganancia: 1 línea. No compensa salvo limpieza total. |
| `storage.postgres.address` (puerto) | `tcp://postgres...:5432` | Puerto por defecto 5432 (`schema/storage.go` L84-86; `validator/storage.go` L72-73) | A | Cosmético: `tcp://postgres.databases.svc.cluster.local` basta. |
| ``storage.encryption_key: '{{ env `AUTHELIA_STORAGE_ENCRYPTION_KEY` }}'`` | plantilla env | Authelia mapea de forma nativa `AUTHELIA_<CLAVE>` → `storage.encryption_key` (`configuration/helpers.go` L14-18 + `koanf_callbacks.go` L18-22; la clave está en `schema/keys.go` L444) | A | La variable ya está inyectada desde el SealedSecret con el nombre exacto. Comprobar que no salga ningún warning de deprecación al quitar la plantilla (la vía recomendada es `_FILE`). |
| ``storage.postgres.password: '{{ env `AUTHELIA_STORAGE_POSTGRES_PASSWORD` }}'`` | plantilla env | Ídem (`schema/keys.go` L459) | A | Ídem. |
| ``session.secret: '{{ env `AUTHELIA_SESSION_SECRET` }}'`` | plantilla env | Ídem (`schema/keys.go` L443) | A | Ídem. |
| `users_database.yml` → `users.*.disabled` (7 usuarios) | `false` | `false` (`internal/authentication/file_user_provider_database.go` L251 `default=false`) | A | Ninguno. 7 líneas. |
| `log.level` | `debug` | `info` (`schema/log.go` L16-19) | D | Dudoso: ¿se dejó debug a propósito en producción? |
| `log.format` | `json` | `text` | D | Para Loki. |
| `telemetry.metrics.enabled` | `true` | `false`; dirección por defecto `tcp://:9959/metrics` (`schema/telemetry.go` L27-29) | D | `u.metrics(port='9959')` ya coincide con el puerto por defecto (bien). |
| `authentication_backend.file.path` | `/config/users_database.yml` | Sin default, obligatorio (`validator/authentication.go` L62-63) | D | — |
| Ruta del config (`/config/configuration.yml`) | montaje ConfigMap en `/config` | `X_AUTHELIA_CONFIG=/config/configuration.yml` (skopeo, Env de la imagen) | — | Ya usa el default, nada que cambiar. |
| `notifier.smtp.subject` | `[NAS] {title}` | `[Authelia] {title}` (`schema/notifier.go` L53) | D | Intencionado. |
| `notifier.smtp.address` puerto 587 | `smtp://...:587` | `smtp` → 25 (`schema/notifier.go` L51) | D | Necesario. |
| `identity_providers.oidc.cors.endpoints` | lista de 6 | Sin default (`validator/idp.go` L625-628 solo valida) | D | — |

### synapse (`ghcr.io/element-hq/synapse:v1.166.0`)

Fuentes: `synapse/config/*.py`, `docs/usage/configuration/config_documentation.md` y `docker/start.py` @ `v1.166.0`; Env/Entrypoint de la imagen vía skopeo.

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `data_directory` | `/data` | **No es una clave de `homeserver.yaml`**: solo existe el flag CLI `--data-directory` para `--generate-config` (`synapse/config/_base.py` L780-787, L841-845); ningún `read_config` lee `data_directory` | C | Sin efecto. Se puede borrar. |
| `experimental_features.msc3202_device_masquerading` | `true` | No se lee en `synapse/config/experimental.py` @v1.166.0 (solo aparecen `msc2409_to_device_messages_enabled` L85 y `msc3202_transaction_extensions` L92); el código de upstream solo lo menciona en `docker/complement/conf/...` | C | Sin efecto. Borrarlo; los otros dos flags sí hacen falta (D). |
| `form_secret_path` | `/secrets/form_secret` | `null`; solo lo usa `ConsentURIBuilder` (`synapse/api/urls.py` L45-49), es decir, los formularios de User Consent, que no están configurados (doc L3386-3392) | C | Sin efecto sin `user_consent`. Al quitarlo, la clave `form_secret` del SealedSecret se queda sin uso (se puede dejar o volver a sellar sin ella). |
| Volumen `data` (emptyDir en `/data`) | emptyDir | En modo `run`, `start.py` no escribe ni hace chown en `/data` (L236-314); con `data_directory` muerto, nada de la config apunta ahí | C (dudoso) | Antes de quitarlo, comprobar que no hay ficheros en `/data` del pod en ejecución. Si se aplica la B de abajo, `/data` pasaría a ser el directorio de config. |
| `oidc_providers[].discover` | `true` | `true` (doc L3685) | A | Ninguno. |
| `listeners[1].bind_addresses` (metrics) | `['0.0.0.0']` | Listener `metrics` sin `bind_addresses` → `["0.0.0.0"]` (`synapse/config/server.py` L1215-1218) | A | Ninguno. |
| `listeners[0].bind_addresses` (http) | `['0.0.0.0']` | `["::", "0.0.0.0"]` (`server.py` L76, L1220) | D | Distinto (añade `::`). Se podría quitar si el pod tiene IPv6 en su netns; si no, riesgo de fallo de bind. Dejar. |
| `SYNAPSE_CONFIG_PATH=/config/homeserver.yaml` + montaje ConfigMap en `/config` | env + mount | `SYNAPSE_CONFIG_DIR` por defecto `/data` → `/data/homeserver.yaml` (`docker/start.py` L279-283) | B | Montar el ConfigMap en `/data` (o un volumen projected en `/data`) y borrar la env. Sin datos que mover (hoy `/data` es emptyDir). Reinicio normal. |
| `signing_key_path` | `/keys/signing.key` | `<dir del config>/<server_name>.signing.key` (`synapse/config/key.py` L131-135) → `/data/matrix.danielramos.me.signing.key` si se aplica la B anterior | B | Requiere un volumen projected (ConfigMap + Secret con `items.path: matrix.danielramos.me.signing.key`) en `/data`. La clave no cambia, solo la ruta: sin impacto en federación ni tokens. Ganancia: 1 línea + 1 montaje; complejidad media. |
| `media_store_path` | `/media` (hostPath `/cold-data/synapse/media`) | `"media_store"` **relativo al CWD** (`synapse/config/repository.py` L213-214); la imagen no tiene WorkingDir → `/media_store` | B ⚠ depende de Reorganizar el almacenamiento | Habría que montar el hostPath en `/media_store`. Frágil: depende del CWD de la imagen. Synapse guarda IDs de media, no rutas absolutas, en la BD (no verificado en el código fuente). No recomendado. |
| `public_baseurl` | `https://matrix.danielramos.me` | `https://<server_name>/`, el mismo valor, **pero** fijarlo explícitamente activa `serve_client_wellknown = True` (`server.py` L456-464) | D | No es redundante: quitarlo apaga el `.well-known/matrix/client`. |
| `database.txn_limit` | `10000` | `0` (doc L1529) | D | Intencionado. |
| `macaroon_secret_key_path` | `/secrets/macaroon_secret_key` | Fallback: `registration_shared_secret` y luego derivado de la signing key (`key.py` L196-203) | D | Quitarlo cambia la clave → invalida los macaroons vivos (login tokens/sesiones SSO en curso). No compensa. |
| `registration_shared_secret_path` | `/secrets/...` | `null` | D (dudoso) | Solo hace falta para `register_new_matrix_user`/la API de admin de registro; con password desactivado + OIDC puede que sobre. Decisión del usuario. |
| `rc_joins`/`rc_invites`/`rc_message` | 1000/1000 | p. ej. `rc_message` 0.2/10 (`ratelimiting.py` L89-97) | D | Nota: el registro del appservice ya tiene `rate_limited: false`, que exime a los usuarios del puente; estos `rc_*` solo afectan a usuarios humanos (doble puppeting). Revisar si siguen haciendo falta. |
| `oidc_providers[].user_profile_method` | `userinfo_endpoint` | `auto` (doc L3737) | D | Necesario (Authelia no mete los claims de perfil en el id_token). |
| `oidc_providers[].scopes` | `[openid, profile, email]` | `["openid"]` (doc L3725) | D | — |
| `report_stats`, `server_name`, `listeners.port/type/x_forwarded/resources`, `app_service_config_files`, `password_config.enabled: false`, `enable_metrics`, `suppress_key_server_warning`, OIDC `allow_existing_users`/templates | — | Obligatorios o distintos del default | D | — |

### mautrix-whatsapp (`dock.mau.dev/mautrix/whatsapp:v0.2611.0`)

Fuentes: `bridgev2/matrix/mxmain/{main.go,example-config.yaml}` y `bridgev2/bridgeconfig/appservice.go` de mautrix-go `v0.33.0` (la versión de `go.mod` en el tag); `pkg/connector/{example-config.yaml,connector.go}` y `docker-run.sh` de mautrix/whatsapp @ `v0.2611.0`. La imagen tiene `WorkingDir=/data` y `UID=1337` (skopeo). El bridge rellena las claves ausentes con el example (`configupgrade.Do`, `main.go` L347-360), así que el default de cada clave es el valor del example.

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| Arg `-r /data/registration.yaml` | flag | El path solo se usa en `GenerateRegistration` (`-g`) (`mxmain/main.go` L43, L143, L201); en runtime el bridge **no lee** el registration | C | Sin efecto. |
| Montaje `/data/registration.yaml` + ConfigMap `registration-yaml` + `envsubst` del registration en el init container | render | Ídem: el bridge no lo lee. Synapse lee **su propia** copia sellada (`matrix-registration-sealed-secret`), no esta plantilla | C | Sin efecto en el pod del bridge. Ojo: el comentario "single source of truth, owned by Synapse" es falso hoy, porque Synapse no usa `synapse.registration.yaml`; existen dos copias del registration que pueden divergir. |
| Arg `-c /data/config.yaml` | flag | `config.yaml` relativo (`main.go` L40) + `WorkingDir=/data` → `/data/config.yaml` | A | Ninguno (depende del WorkingDir de la imagen). |
| Arg `-n` / override de `command` | flag | `false` | D | Necesario: config read-only + saltarse el `yq`/`chown` de `docker-run.sh`. Efecto colateral: al saltarse `su-exec $UID:$GID`, **el bridge corre como root** (UID 1337 previsto). Ver la regla `runAsUser` de AGENTS.md. |
| `appservice.port` | `29318` | `$<<or .DefaultPort 8008>>` con `DefaultPort: 29318` (`connector.go` L90) | A | Ninguno. |
| `appservice.id` | `whatsapp` | `$<<.NetworkID>>` = `whatsapp` (`connector.go` L88) | A | Ninguno. |
| `appservice.bot.username` | `whatsappbot` | `$<<.NetworkID>>bot` = `whatsappbot` | A | Ninguno. |
| `appservice.bot.displayname` | `WhatsApp bridge bot` | `$<<.DisplayName>> bridge bot` = `WhatsApp bridge bot` (`connector.go` L85) | A | Ninguno. |
| `appservice.username_template` | `whatsapp_{{.}}` | `$<<.NetworkID>>_{{.}}` = `whatsapp_{{.}}` | A | Ninguno. |
| `appservice.ephemeral_events` | `true` | `true` (example L268) | A | Ninguno. |
| `appservice.address` | URL del Service | `http://localhost:29318` | D (dudoso) | En runtime solo alimenta `Registration.URL` en memoria (`bridgeconfig/appservice.go` L65-76); no está claro que tenga efecto si el registration se escribe a mano. No lo marco C porque no tengo una fuente que pruebe que no se usa. |
| `appservice.hostname` | `0.0.0.0` | `127.0.0.1` | D | Necesario. |
| `database.type` | `postgres` | `postgres` (example L184) | A | Ninguno. |
| `network.history_sync.max_initial_conversations` | `-1` | `-1` (`pkg/connector/example-config.yaml` L99) | A | Ninguno. |
| `logging.min_level` | `debug` | `debug` (example L544) | A | Ninguno. |
| `logging.writers` | solo stdout | stdout + fichero `./logs/bridge.log` | D | Necesario para quitar el writer de fichero. |
| `backfill.*`, `encryption.allow/default/appservice`, `encryption.pickle_key`, `history_sync.request_full_sync`, `full_sync_config.days_limit`, `bridge.permissions`, `homeserver.*`, `database.uri`, tokens | — | Distintos del default u obligatorios (`pickle_key: generate` no se puede usar con `-n` + RO) | D | — |
| `synapse.registration.yaml`: `rate_limited: false`, `de.sorunome.msc2409.push_ephemeral`, `org.matrix.msc3202` | — | Synapse: `rate_limited` true, el resto false (`synapse/config/appservice.py` L186, L195) | D | Necesarios (aunque, como se dice arriba, Synapse no lee esta plantilla). |

#### PRs sugeridas
- [A] authelia: quitar de los 11 clientes OIDC `public: false`, `authorization_policy: two_factor`, `require_pkce: false`/`pkce_challenge_method: ''`, `response_types: [code]`, `grant_types: [authorization_code]`, `*_signed_response_alg: none` y `token_endpoint_auth_method` cuando coincide con el default; quitar `jwks[].algorithm`. Toca `lib/auth/authelia/authelia.config.yml` (~100 líneas menos).
- [A] authelia: quitar las 3 plantillas `{{ env ... }}` (encryption_key, postgres.password, session.secret) y el `:5432`; dejar que Authelia lea `AUTHELIA_*` de forma nativa. Toca `lib/auth/authelia/authelia.config.yml`.
- [A] authelia: quitar `disabled: false` de `users_database.yml`. Toca `lib/auth/authelia/users_database.yml`.
- [C] synapse: borrar `data_directory`, `msc3202_device_masquerading` y `form_secret_path` (+ el volumen emptyDir `/data` si se confirma que está vacío). Toca `lib/communications/synapse/synapse.homeserver.yaml` y `synapse.libsonnet`.
- [A] synapse: quitar `discover: true` y `bind_addresses` del listener de métricas. Toca `lib/communications/synapse/synapse.homeserver.yaml`.
- [C] mautrix-whatsapp: quitar `-r`, el montaje `/data/registration.yaml`, el ConfigMap `registrationConfig` y el `envsubst` del registration. Decidir cuál es la fuente única del registration: o Synapse renderiza la plantilla, o se borra `synapse.registration.yaml`. Toca `lib/communications/mautrix-whatsapp/mautrix-whatsapp.libsonnet` (y `synapse.libsonnet`/`synapse.registration.yaml` según la decisión).
- [A] mautrix-whatsapp: quitar `appservice.port/id/bot/username_template/ephemeral_events`, `database.type`, `max_initial_conversations`, `logging.min_level` y `-c /data/config.yaml`. Toca `mautrix-whatsapp.config.yaml` y `.libsonnet`.
- [B] synapse (opcional, baja prioridad): volumen projected en `/data` con `homeserver.yaml` + `matrix.danielramos.me.signing.key` para borrar `SYNAPSE_CONFIG_PATH` y `signing_key_path`. Toca `synapse.libsonnet` y `synapse.homeserver.yaml`. No se recomienda la B de `media_store_path` (⚠ depende de Reorganizar el almacenamiento).

## Negocio y juegos

Fuentes consultadas (revisión exacta de cada imagen, obtenida con `skopeo inspect` → label `org.opencontainers.image.revision`):

- facturascripts `2026.72`: core `NeoRazorX/facturascripts@v2026.72` (`Core/Tools.php`, `Core/Kernel.php`, `index.php`, `Core/Controller/Installer.php`, `Core/Base/DataBase/*`); imagen `FacturaScripts/docker-facturascripts@HEAD` (`Dockerfile`, `facturascripts.sh`); base `docker-library/php` 8.4 apache (`APACHE_RUN_USER` = `www-data` vía `/etc/apache2/envvars`, confirmado en el historial de la imagen).
- wger `2.7` (revisión `83005f7d`): `settings/main.py`, `settings/settings_global.py`, `extras/docker/production/{entrypoint.sh,celery/start-*,Dockerfile}`; config de la imagen: `WORKDIR /home/wger/src`, `DJANGO_SETTINGS_MODULE=settings.main`.
- nginx `1.31.10-alpine` (sidecars de wger/squaremap): defaults de las directivas en nginx.org (`ngx_http_core_module`, `ngx_http_index_module`, `ngx_http_proxy_module`).
- itzg/minecraft-server `java25` (revisión `2ad126f9`): `docs/variables.md`, `docs/configuration/server-properties.md`, `docs/types-and-platforms/server-types/paper.md`, `scripts/start-configuration`, `scripts/start-deployPaper`, `files/server.properties`, `files/property-definitions.json`; Env de la imagen: `TYPE=VANILLA`, `VERSION=LATEST`, `EULA=`, `UID=1000`, `GID=1000`, `WORKDIR /data`.
- itzg/mc-router `1.57.2` (revisión `904bd629`): `README.md` (salida de `-help`), `server/configs.go`, `server/connector.go`, `server/k8s.go`; imagen `USER 65532`.
- itzg/mc-backup `2026.11.2` (revisión `d57ec622`): `scripts/opt/backup-loop.sh`, `scripts/bin/backup`, `README.md`; imagen `WORKDIR /backups`, `CMD ["loop"]`.
- itzg/mc-monitor `1.21.1` (exporter): `README.md@1.21.1`.
- squaremap: `jpenilla/squaremap` `Config.java` (rama main; el plugin se instala sin fijar versión vía `MODRINTH_PROJECTS`).

---

### facturascripts (`docker.io/facturascripts/facturascripts:2026.72`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `FS_DB_TYPE_CHECK` (config.php) | `true` | `true`: es el único punto de uso, `Tools::config('db_type_check', true)` en `Core/Base/DataBase/DataBaseEngine.php:198` | A | Ninguno. El instalador lo escribe por costumbre, pero no hace falta. |
| `FS_COOKIES_EXPIRE` | `31536000` | Sin default efectivo: `Response.php:80`, `Base/Controller.php:239`, `Template/Controller.php:191` y `EditUser.php:211` hacen `time() + Tools::config('cookies_expire')` sin fallback, así que sin la constante la cookie caduca al instante. El `31536000` solo es default en `Login` | D | Dudosa: parece redundante, pero no lo es. |
| `FS_LANG` | `es_ES` | `Kernel::init` cae a `es_ES`, pero `MenuTemplate.html.twig`/`MicroTemplate.html.twig` y `Translator.php:162,197` usan `constant('FS_LANG')` sin fallback | D | Dudosa: quitarla rompe las plantillas Twig (constante no definida). |
| `FS_DEBUG` | `false` | Sin default: hay usos directos de la constante `FS_DEBUG` (p. ej. `FS_DEBUG ? ... : ...`) | D | Dudosa: quitarla da error de constante no definida. |
| `FS_ROUTE` | `''` | `Tools::config('route', '/')` en 4 sitios → `'/'` ≠ `''` | D | Rutas y paths de cookies cambiarían. |
| `FS_DB_FOREIGN_KEYS` | `true` | Sin default: `PostgresqlQueries.php:381` evalúa `null` como falsy, así que sin la constante cambia la comparación de FKs | D | Dudosa. |
| `FS_TIMEZONE` | `Atlantic/Canary` | `Europe/Madrid` (`index.php:42`) | D | — |
| `FS_DB_PORT` | `5432` | Sin default: `PostgresqlEngine.php:147` concatena `port=` + `Tools::config('db_port')` sin fallback | D | Dudosa: parece el default de libpq, pero sin la constante la cadena de conexión queda mal formada. |
| `APACHE_RUN_USER` / `APACHE_RUN_GROUP` | `#1000` | `www-data` (uid 33) (`docker-library/php` apache: `: ${APACHE_RUN_USER:=www-data}` en `/etc/apache2/envvars`) | B | Si se hiciera `chown 33:33` de `/data/facturascripts/{plugins,myfiles}`, ambas variables sobrarían. Riesgo: cambia el owner de los datos (facturas en MyFiles), y el CronJob `facturascripts-myfiles-backup` corre con `runAsUser: 1000`, así que habría que cambiarlo también. El destino `/cold-data/contabilidad` ⚠ depende de Reorganizar el almacenamiento. Beneficio bajo, **no recomendado**. |
| `command` (bash wrapper) | copia `/usr/src/facturascripts/*`, copia `htaccess-sample` → `.htaccess` y hace `exec apache2-foreground` | `CMD facturascripts` (`facturascripts.sh`): la misma copia, pero **sin** crear `.htaccess` y **sin** `exec` | D | Dudosa. No es redundante: el upstream nunca crea `.htaccess` (el `cp *` no copia dotfiles, y aquí no se pasa por el instalador porque `config.php` ya viene montado), y sin `exec` Apache no sería PID 1 (afecta a las señales). Hay que mantenerlo. |
| containerPort `80` / mounts `Plugins`, `MyFiles`, `config.php` | — | `EXPOSE 80`; las rutas son las nativas del core | D | Ya coinciden con los defaults. No hay nada que adaptar. |

### wger (`docker.io/wger/server:2.7`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `NUMBER_OF_PROXIES` | `1` | `env.int('NUMBER_OF_PROXIES', 1)` (`settings/main.py`) | A | Se puede borrar. ⚠ Aparte: delante hay Traefik + nginx (2 saltos que añaden XFF), así que el valor correcto para el throttling de DRF probablemente sea `2`. Hay que revisarlo antes de borrarlo. |
| `DJANGO_DB_PORT` | `5432` | `env.int('DJANGO_DB_PORT', 5432)` | A | Ninguno. |
| `DJANGO_COLLECTSTATIC_ON_STARTUP` | `True` | `${DJANGO_COLLECTSTATIC_ON_STARTUP:-True}` (`entrypoint.sh`) | A | Ninguno. |
| `SYNC_EXERCISE_IMAGES_CELERY` | `False` | `env.bool(..., False)` | A | Ninguno. |
| `SYNC_EXERCISE_VIDEOS_CELERY` | `False` | `env.bool(..., False)` | A | Ninguno. |
| `SYNC_INGREDIENTS_CELERY` | `False` | `env.bool(..., False)` | A | Ninguno. |
| `CACHE_API_EXERCISES_CELERY` | `False` | `env.bool(..., False)` | A | Ninguno. |
| `WGER_INSTANCE` | `https://wger.de` | Ni `main.py` ni ningún `.py` de la 2.7 la lee del entorno. `WGER_SETTINGS['WGER_INSTANCE']` está fijo a `'https://wger.de'` en `settings_global.py:673` | C | Variable muerta, y además igual al valor fijo. Se puede borrar sin riesgo. |
| `SIGNING_KEY` (clave en `wger.secrets.json`) | (sellado) | En 2.7 nada lee `SIGNING_KEY` del entorno: `SIMPLE_JWT['SIGNING_KEY']` se deriva de `JWT_PRIVATE_KEY` (`main.py:293`) | C | Variable muerta. ⚠ Lo grave es que **no** definimos `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY`, y `main.py` avisa de que la autenticación JWT no funcionará (afecta a la app móvil/API JWT). Hay que verificarlo en Loki; puede requerir `manage.py generate-jwt-keys`. |
| workingDir del Job `wger-provision-oidc` | `/home/wger/src` | `WORKDIR /home/wger/src` (config de la imagen y `Dockerfile:85`) | A | Ninguno. |
| `DJANGO_DEBUG` | `False` | `settings/main.py`: `False`; pero `entrypoint.sh` solo corre `collectstatic` si `"$DJANGO_DEBUG" == "False"` literal | D | Dudosa: si se quita, deja de ejecutarse `collectstatic` y el emptyDir `static` queda vacío. Hay que mantenerla. |
| `DJANGO_CACHE_CLIENT_CLASS` | `django_redis.client.DefaultClient` | `''` en `main.py` (se pasa tal cual a `OPTIONS`) | D | Dudosa: coincide con el default de django-redis, pero wger le pasaría `''` explícito. Hay que mantenerla. |
| `CELERY_WORKER_CONCURRENCY` | `2` | `1` (`start-worker`) | D | — |
| `TIME_ZONE` | `Atlantic/Canary` | `Europe/Berlin` | D | El CHANGELOG de la 2.7 pide no cambiarla tras la migración. |
| `EMAIL_HOST_USER` / `EMAIL_HOST_PASSWORD` | `''` | Sin default (`env.str(...)` cuando `ENABLE_EMAIL`) | D | Obligatorias con email activado. |
| `EMAIL_USE_TLS` | `False` | `True` | D | — |
| mounts `/home/wger/static`, `/home/wger/media`, `/home/wger/beat` | — | `DJANGO_STATIC_ROOT`/`DJANGO_MEDIA_ROOT` por defecto y `--schedule /home/wger/beat/...` (`start-beat`) | D | Ya en rutas por defecto (sin override). Media en `/cold-data/wger/media` ⚠ depende de Reorganizar el almacenamiento. |
| nginx: `proxy_http_version 1.1` | `1.1` | `Default: proxy_http_version 1.1;` (nginx.org, `ngx_http_proxy_module`) | A | Ninguno. |
| nginx: `listen 80` | `80` | `Default: listen *:80 \| *:8000;` (`*:80` si el master corre como root, como en la imagen oficial) | A | Ninguno (es cosmético; muchos lo dejan explícito). |
| nginx: `proxy_redirect off`, timeouts `86400s`, `client_max_body_size 100M`, headers | — | `proxy_redirect default`, `60s`, `1m` | D | — |

Resto de env (`SITE_URL`, `CSRF_TRUSTED_ORIGINS`, `X_FORWARDED_PROTO_HEADER_SET`, `ALLOW_*`, `DJANGO_DB_*`, `USE_CELERY`, `CELERY_*`, `DJANGO_CACHE_*`, `SYNC_EXERCISES_CELERY`, `EXPOSE_PROMETHEUS_METRICS`, `WGER_SOCIAL_PROVIDERS`, `DJANGO_SETTINGS_MODULE`, `ENABLE_EMAIL`, `EMAIL_HOST/PORT`, `FROM_EMAIL`, `WGER_USE_GUNICORN`, `DJANGO_PERFORM_MIGRATIONS`): D, todos distintos del default u obligatorios. `OIDC_CLIENT_ID`/`OIDC_ADMIN_USERNAME` son nuestros (los lee nuestro script).

### mc-router (`docker.io/itzg/mc-router:1.57.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `securityContext.runAsUser` | `1000` | Imagen `USER 65532` (no root) | B | Si se quita, el contenedor corre como 65532 y `runAsNonRoot: true` sigue cumpliéndose. Riesgo nulo: binario estático, sin volúmenes, `readOnlyRootFilesystem`. |
| `--auto-scale-down-after=1h` | `1h` | `10m0s` (`-help`) | D | — |
| `--auto-scale-loading-motd` | texto | `""` | D | La ayuda dice "Docker servers", pero `server/connector.go:431` lo usa también con k8s. Es efectivo. |
| `KUBE_NAMESPACE` | namespace del pod | `""` = todos (`-kube-namespace`) | D | Necesario: el Role solo da permisos en `games`. |
| containerPort `25565` | — | `-port` default `25565` | D | No pasamos `--port`, ya está en el default. |

### minecraft (`docker.io/itzg/minecraft-server:java25`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `RCON_PORT` | `25575` | `: "${RCON_PORT:=25575}"` (`scripts/start-configuration:20`); `docs/variables.md` | A | Ninguno. El containerPort `rcon` 25575 sigue haciendo falta. |
| `ONLINE_MODE` | `TRUE` | `online-mode=true` en `files/server.properties` de la imagen (base del `server.properties` generado). Default vanilla `true` | A | Ninguno. Ojo: solo aplica si se cambiara a mano en `/data/minecraft/server.properties`. Al quitar la env, el valor actual del fichero se conserva (mc-image-helper solo escribe las env definidas). |
| `PAPER_CHANNEL` | `experimental` | `default` (`start-deployPaper`) | D | Dudosa, sin fuente: con `PAPER_BUILD` fijado no he verificado si `mc-image-helper install-paper --build` sigue filtrando por canal. La doc dice que la 26.x solo tiene builds experimentales. Hay que mantenerla. |
| `EXISTING_OPS_FILE` | `SYNCHRONIZE` | `SYNC_FILE_MERGE_LIST` (`docs/configuration/server-properties.md`) | D | Comportamiento distinto: SYNCHRONIZE elimina los ops añadidos in-game. |
| `DIFFICULTY` | `hard` | `easy` | D | — |
| `MEMORY` | `4G` | `1G` | D | — |
| `USE_AIKAR_FLAGS` | `true` | `false` | D | — |
| `TYPE` / `VERSION` / `PAPER_BUILD` | `PAPER` / `26.3` / `174` | `VANILLA` / `LATEST` / último | D | — |
| `EULA` | `TRUE` | vacío, obligatoria | D | — |
| mount `/data` | hostPath `/data/minecraft` | `WORKDIR`/`VOLUME /data` | D | Ya en la ruta por defecto. |
| `runAsUser/runAsGroup 1000` | `1000` | Imagen `UID=1000`, `GID=1000` | D | Coincide con el uid de la imagen (patrón recomendado del repo: evita el `chown` del entrypoint). Mantener. |

### minecraft-exporter (`docker.io/itzg/mc-monitor:1.21.1`, vive en `lib/games/minecraft/`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `:25565` en `--servers=minecraft.games.svc.cluster.local:25565` | `:25565` | "when port is omitted 25565 is used" (README `export-for-prometheus`) | A | Ninguno (cosmético). |
| containerPort `8080` | `8080` | `-port` default `8080` | D | No pasamos `--port`, ya está en el default. |

### minecraft-backup (`docker.io/itzg/mc-backup:2026.11.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `SRC_DIR` | `/data` | `: "${SRC_DIR:=/data}"` (`backup-loop.sh:17`) | A | Ninguno. |
| `RCON_PORT` | `25575` | `: "${RCON_PORT:=25575}"` (`backup-loop.sh:33`) | A | Ninguno. |
| `BACKUP_INTERVAL` | `0` | `24h` (`backup-loop.sh:22`) | B | Si el contenedor arranca con `args: ['now']`, `scripts/bin/backup` exporta `ONE_SHOT=true`: el bucle no hace `sleep` inicial y sale tras un backup (`backup-loop.sh` "if is_one_shot; then break"). Sobran tanto `BACKUP_INTERVAL` como `INITIAL_DELAY`. Riesgo bajo: es el modo pensado para ejecuciones puntuales y no toca datos. |
| `INITIAL_DELAY` | `0` | `2m` | B | Ver la fila anterior (se elimina junto con `BACKUP_INTERVAL` al pasar a `now`). |
| `RESTIC_HOSTNAME` | `minecraft` | Alias legacy: `RESTIC_HOST:=${RESTIC_HOSTNAME:-$(hostname)}`. El README lo llama "legacy" | C | Sigue funcionando, pero está deprecada: renombrarla a `RESTIC_HOST`. El valor hay que mantenerlo (el hostname del pod del CronJob es aleatorio y rompería la agrupación de `forget`). |
| `BACKUP_NAME` | `minecraft` | `world` | B | **No recomendado**: es el tag de restic, y `forget --tag` filtra por él (`backup-loop.sh:463,548`). Con `world`, los snapshots antiguos con tag `minecraft` dejarían de podarse. Habría que retaguearlos (`restic tag`). El repo está en `/cold-data/minecraft` ⚠ depende de Reorganizar el almacenamiento. |
| `RCON_HOST` | `minecraft` | `localhost` | D | Pod separado (CronJob). |
| `RESTIC_REPOSITORY` | `/backups` | Sin default (obligatoria con restic) | D | El mount `/backups` coincide con `DEST_DIR`/`WORKDIR`/`VOLUME` por defecto. ⚠ hostPath `/cold-data/minecraft` depende de Reorganizar el almacenamiento. |
| `BACKUP_METHOD`, `PRUNE_RESTIC_RETENTION` | `restic`, `--keep-daily 7 ...` | `tar`, `--keep-within 7d` | D | — |

### squaremap (nginx `docker.io/nginx:1.31.10-alpine` sirviendo `/data/minecraft/plugins/squaremap/web`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `index index.html;` | `index.html` | `Default: index index.html;` (nginx.org `ngx_http_index_module`) | A | Ninguno. |
| `server_name _;` | `_` | `Default: server_name "";`. Con un único server block no tiene efecto | A | Ninguno. |
| `listen 80;` | `80` | `Default: listen *:80` (el master corre como root) | A | Ninguno. `listen [::]:80` **no** es default (IPv6): D. |
| `location / { try_files $uri $uri/ =404; }` | — | El handler estático por defecto se comporta casi igual (distinto para directorios sin `/`) | D | "Casi igual" no cuenta como redundante. Quitarla es posible, pero cambia levemente el comportamiento con directorios. |
| `root /usr/share/nginx/html;` | — | `Default: root html;` (= `/etc/nginx/html`) | D | Necesaria. |
| `location /tiles/` `Cache-Control: no-cache` | — | Sin `Cache-Control` | D | Es la única razón de ser del fichero. |
| hostPath `.../plugins/squaremap/web` | — | `settings.web-directory.path` default `web` (`Config.java`) dentro de la carpeta del plugin | D | Ya en la ruta por defecto. No se usa el webserver interno de squaremap (puerto 8080 del pod minecraft) porque mc-router escala el server a 0 y el mapa dejaría de servirse. |

#### PRs sugeridas
- [A] wger: quitar `NUMBER_OF_PROXIES` (o mejor, revisar si debe ser `2`), `DJANGO_DB_PORT`, `DJANGO_COLLECTSTATIC_ON_STARTUP`, `SYNC_EXERCISE_IMAGES_CELERY`, `SYNC_EXERCISE_VIDEOS_CELERY`, `SYNC_INGREDIENTS_CELERY`, `CACHE_API_EXERCISES_CELERY` y el `withWorkingDir` del Job. Ficheros: `lib/business/wger/wger.libsonnet`.
- [A] wger nginx: quitar `proxy_http_version 1.1` (y opcionalmente `listen 80`). Ficheros: `lib/business/wger/wger.nginx.conf`.
- [C] wger: quitar `WGER_INSTANCE` y la clave `SIGNING_KEY` del secreto, y abrir aparte una tarea para generar `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY`. Ficheros: `lib/business/wger/wger.libsonnet`, `lib/business/wger/wger.secrets.json`.
- [A] facturascripts: quitar `define('FS_DB_TYPE_CHECK', true);`. Ficheros: `lib/business/facturascripts/facturascripts.config.php`.
- [A] minecraft: quitar `RCON_PORT` y `ONLINE_MODE`. Ficheros: `lib/games/minecraft/minecraft.libsonnet`.
- [A] minecraft-exporter: quitar `:25565` de `--servers`. Ficheros: `lib/games/minecraft/minecraft-exporter.libsonnet`.
- [A] minecraft-backup: quitar `SRC_DIR` y `RCON_PORT`. Ficheros: `lib/games/minecraft-backup/minecraft-backup.libsonnet`.
- [C] minecraft-backup: renombrar `RESTIC_HOSTNAME` → `RESTIC_HOST`. Ficheros: `lib/games/minecraft-backup/minecraft-backup.libsonnet`.
- [B] minecraft-backup: `container.withArgs(['now'])` y quitar `BACKUP_INTERVAL` e `INITIAL_DELAY`. Ficheros: `lib/games/minecraft-backup/minecraft-backup.libsonnet`.
- [B] mc-router: quitar `runAsUser: 1000` (usar el `USER 65532` de la imagen). Ficheros: `lib/games/mc-router/mc-router.libsonnet`.
- [A] squaremap: quitar `index index.html;`, `server_name _;` y `listen 80;`. Ficheros: `lib/games/squaremap/squaremap.nginx.conf`.

## Bases de datos

Fuentes consultadas (todas a la versión exacta de `lib/versions.json`):
- **CouchDB 3.5.3**: `rel/overlay/etc/default.ini`, `src/chttpd/src/chttpd_util.erl`, `chttpd_auth.erl`, `chttpd.erl`, `chttpd_cors.erl` + `chttpd_cors.hrl` (tag `3.5.3` de apache/couchdb); `apache/couchdb-docker/3.5.3/{docker-entrypoint.sh,10-docker-default.ini}`; `skopeo inspect` de la imagen.
- **gesellix/couchdb-prometheus-exporter v30.17.0**: `couchdb-exporter.go`, `Dockerfile` (tag) + `skopeo inspect`.
- **linuxserver/mariadb 11.4.8-r0-ls201**: `Dockerfile`/`readme-vars.yml` (tag), base `linuxserver/docker-baseimage-alpine@3.22` `init-adduser/run`; `skopeo inspect`.
- **mysqld-exporter v0.21.0**: `mysqld_exporter.go` (tag).
- **ghcr.io/immich-app/postgres 17-vectorchord0.4.3-…**: `skopeo inspect` (PGDATA, Cmd, Entrypoint); `postgres/postgres@REL_17_6 configure.ac` (DEF_PGPORT).
- **postgres-exporter v0.21.1**: `cmd/postgres_exporter/main.go`, `exporter/{datasource,namespace}.go` (tag).
- **valkey 9.2.1-alpine / redis_exporter v1.99.0**: `skopeo inspect`.
- **Kubernetes 1.29 API** (docs vendorizadas en `vendor/github.com/jsonnet-libs/k8s-libsonnet/1.29`): `CronJobSpec`, `SecretVolumeSource`.
- **MariaDB 11.4.8**: `cmake/mysql_version.cmake` (MYSQL_TCP_PORT).

---

### couchdb (`docker.io/apache/couchdb:3.5.3`)
Fichero: `lib/databases/couchdb/couchdb.config.ini` (montado en `/opt/couchdb/etc/local.d/`), `couchdb.libsonnet`.

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `[chttpd_auth] require_valid_user` | `true` | No se lee en esa sección. 3.5.3 solo lee `require_valid_user` de `[chttpd]` (fallback `[httpd]`): `chttpd_util:get_chttpd_config_boolean` y `chttpd_auth:party_mode_handler` → `config:get_boolean("chttpd", ...)` | **C** | Muerta: la que manda es `[chttpd] require_valid_user = true` (que ya está). Borrar sin efecto. Es un resto copiado de la guía de Obsidian LiveSync. |
| `[httpd] enable_cors` | `true` | `[httpd]` solo es fallback de `[chttpd]` (`chttpd_util:get_chttpd_config_boolean` lee `chttpd` y si falta `httpd`); `default.ini` dice "These settings were moved to [chttpd] … enable_cors" | **C** | Sombreada por `[chttpd] enable_cors = true`, que ya está. Borrar sin efecto. |
| `[chttpd] max_http_request_size` | `4294967296` | `4294967296` (`default.ini` L264 `;max_http_request_size = 4294967296 ; 4GB`; `chttpd.erl` L831 default 4294967296) | **A** | Idéntico al default. Borrar sin efecto. |
| `[httpd] WWW-Authenticate` | `Basic realm="couchdb"` | Sin valor (`undefined`). Se lee vía `chttpd_util:get_chttpd_config` (`chttpd` → fallback `httpd`), así que SÍ funciona. Sin él, con `require_valid_user=true`, un 401 `unauthorized` ya envía `WWW-Authenticate: Basic realm="server"` (`chttpd.erl` L1230-1253) | **D** (dudosa) | "Casi igual", no redundante: el nuestro aplica a todos los 401 y cambia el realm. Probablemente prescindible para LiveSync, pero requiere probar el plugin (móvil + escritorio). Si se mantiene, moverlo a `[chttpd]` sería más canónico. |
| `[couchdb] single_node` | `true` | `false` (`default.ini` L101); el entrypoint de la imagen no lo fija | D | Necesario: crea `_users`/`_replicator`, de las que depende el Job `couchdb-create-user-obsidian`. |
| `[couchdb] max_document_size` | `50000000` | `8000000` (`default.ini` L69) | D | Valor de LiveSync; intencional. |
| `[chttpd] require_valid_user` / `enable_cors` | `true` / `true` | `false` / `false` (`default.ini` L222, L250) | D | Necesarios. |
| `[cors] credentials` / `origins` | `true` / lista Obsidian | `false` / `[]` (`chttpd_cors.erl` `cors_config(...,"origins",[])`, `CORS_DEFAULT_ALLOW_CREDENTIALS false`) | D | Necesarios. |
| `[cors] headers` | `accept, authorization, content-type, origin, referer` | `?SUPPORTED_HEADERS` (19 cabeceras, `chttpd_cors.hrl` L14) | D | Restringe el default (y añade `referer`, que no está en el default). No redundante. |
| `[cors] methods` | `GET, PUT, POST, HEAD, DELETE` | `?SUPPORTED_METHODS` (CONNECT, COPY, DELETE, GET, HEAD, OPTIONS, POST, PUT, TRACE; `chttpd_cors.hrl` L37) | D | Restringe; no redundante. |
| `[cors] max_age` | `3600` | `600` (`CORS_DEFAULT_MAX_AGE`, `chttpd_cors.hrl` L78) | D | Difiere. |
| volumeMount datos | `/opt/couchdb/data` | `VOLUME /opt/couchdb/data` (skopeo) | — | Ya está en la ruta por defecto; nada que adaptar. |
| containerPort | `5984` | `ExposedPorts 5984` | — | Lo necesita el Service. |
| `runAsUser/runAsGroup/fsGroup` | `5984` | La imagen arranca como root (`User: null`) y hace `chown` (entrypoint L43) | D | Necesario (documentado en AGENTS.md). |
| env `COUCHDB_USER/PASSWORD/SECRET` | sellados | Sin default (entrypoint L68-76) | D | Obligatorios. |

### couchdb-exporter (`docker.io/gesellix/couchdb-prometheus-exporter:v30.17.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `TELEMETRY_ADDRESS` | `:9984` | La imagen ya trae `ENV TELEMETRY_ADDRESS="0.0.0.0:9984"` (`Dockerfile` L22 del tag; `skopeo inspect` → Env). El default de código es `localhost:9984`, pero la imagen lo sobrescribe | **A** | Equivalente (escucha en todas las interfaces). El comentario del libsonnet ("Por defecto escucha en localhost") es falso para esta imagen. Borrar env + comentario. Riesgo: si upstream quitase el ENV, el scrape fallaría → el probe `/metrics` lo detectaría enseguida. |
| env `COUCHDB_URI` | `http://couchdb.databases.svc.cluster.local:5984` | `http://localhost:5984` (`couchdb-exporter.go`) | D | Necesario. |
| env `COUCHDB_USERNAME/PASSWORD` | desde Secret | sin default | D | Necesario. |

### mariadb (`lscr.io/linuxserver/mariadb:11.4.8-r0-ls201`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `PUID` / `PGID` | `1000` / `1000` | `911` / `911` (`docker-baseimage-alpine@3.22 init-adduser/run`: `PUID=${PUID:-911}`) | **B** (no recomendado) | Se podría quitar si aceptamos que los ficheros de `/data/mariadb/data` pasen a uid 911. Riesgo: datos de BD en `/data/mariadb/data` cambian de propietario (el init de linuxserver hace chown de `/config` al arrancar, pero conviene `chown -R 911:911` manual y backup previo); reinicio/downtime corto de grimmory. Ganancia mínima (2 líneas) y se pierde la convención uid 1000 del NAS. |
| env `TZ` | `Atlantic/Canary` | No hay `TZ` en la imagen (Env de skopeo) → UTC | D | Intencional (timestamps de logs). |
| env `MYSQL_ROOT_PASSWORD` | sellado | sin default; "valid only for first run" (`readme-vars.yml`), pero también lo usan el upgrade-check y los Jobs | D | Necesario. |
| volumeMount | `/config` | `VOLUME /config`, `DATADIR=/config/databases` (Dockerfile L13-14, L42) | — | Ya en la ruta por defecto. |
| containerPort | `3306` | `ExposedPorts 3306` | — | Lo necesita el Service. |
| scripts `mariadb.create-user.sh` / `create-monitoring-user.sh`: `MYSQL_PORT="3306"` + `-P"$MYSQL_PORT"` | `3306` | Puerto por defecto del cliente MariaDB: `SET_IF_UNSET(MYSQL_TCP_PORT 3306)` (`cmake/mysql_version.cmake@mariadb-11.4.8`) | **A** | Muy bajo valor; borrar la variable y el `-P`. Sin riesgo (Service en 3306). |
| scripts: `MYSQL_USER` default `root` | `root` | El cliente usa el usuario del SO (el Job corre como root) | D | Mejor explícito; no tocar. |

### mariadb-exporter (`quay.io/prometheus/mysqld-exporter:v0.21.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `secret.defaultMode` del volumen my.cnf | `0644` (420) | `0644` — "Defaults to 0644" (`SecretVolumeSource.defaultMode`, API k8s 1.29); `u.volume.fromSealedSecret` no fija modo | **A** | Idéntico al default de Kubernetes. Borrar el mixin `{ secret+: { defaultMode: ... } }` y su comentario. Sin riesgo. |
| arg `--config.my-cnf=/etc/mysqld-exporter/my.cnf` | ruta propia | `.my.cnf` relativo al cwd (`mysqld_exporter.go` L51-53); la imagen no tiene WorkingDir → `/` → `/.my.cnf` | **B** (marginal) | Montar el Secret con `subPath` en `/.my.cnf` y quitar el arg. Riesgo: subPath no recibe actualizaciones en caliente (Reloader reinicia el pod de todas formas); montar un fichero en `/` es menos legible. Probablemente no compensa. |
| containerPort / probe | `9104` | `ExposedPorts 9104` | — | Necesarios para Service/probe. |

### postgres (`ghcr.io/immich-app/postgres:17-vectorchord0.4.3-pgvector0.8.0-pgvectors0.3.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| volumeMount datos | `/var/lib/postgresql/data` | `PGDATA=/var/lib/postgresql/data`, `VOLUME /var/lib/postgresql/data` (skopeo) | — | Ya en el default. Sin `args`/`command`/`-c`: se usa el `Cmd` de la imagen (`config_file=/etc/postgresql/postgresql.conf`). Nada que podar. |
| env `POSTGRES_PASSWORD` | sellado | sin default | D | Obligatorio. |
| CronJobs `postgres-logical-dump/-prune/-restore`: `successfulJobsHistoryLimit` | `3` | `3` — "Defaults to 3" (`CronJobSpec`, API k8s 1.29) | **A** | ×3 CronJobs. Borrar `cronJob.spec.withSuccessfulJobsHistoryLimit(3)`. Sin riesgo. |
| CronJobs: `failedJobsHistoryLimit` | `3` | `1` (`CronJobSpec`) | D | Difiere; intencional para depurar fallos. |
| CronJobs: `concurrencyPolicy` | `Forbid` | `Allow` | D | Necesario (dump/restore no deben solaparse). |
| Jobs/CronJobs: `restartPolicy` | `OnFailure` / `Never` | Un Job no admite `Always` (default de PodSpec) → obligatorio | D | Necesario. |
| scripts `create-user.sh` / `create-monitoring-user.sh`: `POSTGRES_PORT="5432"` + `-p` | `5432` | `DEF_PGPORT` 5432 (`configure.ac@REL_17_6` L157-159) | **A** | Bajo valor. Borrar variable y `-p`. (En `logical-dump/restore.sh` el `PGPORT` es overrideable por env → dejar.) |
| `create-user.sh`: `CREATE DATABASE … ENCODING 'UTF8'` | `UTF8` | Si se omite, hereda el encoding de `template0` = encoding del clúster; la imagen hace initdb con `LANG=en_US.utf8` → UTF8 | **A** (condicional) | Solo si `SELECT pg_encoding_to_char(encoding) FROM pg_database WHERE datname='template0'` devuelve `UTF8` (el clúster pudo inicializarse con otra imagen). Valor dudoso: explícito es más seguro; no merece PR por sí solo. |
| `create-user.sh`: `LC_COLLATE 'C' LC_CTYPE 'C' TEMPLATE template0` | `C` | Clúster en `en_US.utf8` | D | Difiere; intencional (y `restore.sh` depende de ello). |
| Rutas de backup `/cold-data/postgres-backups` → `/backups` | — | — | — | Rutas propias, sin default de imagen. ⚠ depende de Reorganizar el almacenamiento. |

### postgres-exporter (`quay.io/prometheuscommunity/postgres-exporter:v0.21.1`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `postgres-queries.yml` → `pg_backup.master: true` | `true` | Con una sola DSN y sin `--auto-discover-databases`, la DSN ya se marca `server.master = true` (`exporter/datasource.go` L107-109); el filtro `mapping.master && !server.master` (`exporter/namespace.go` L202) nunca salta | **A** | Sin efecto en nuestro despliegue. Solo importaría si algún día se activa auto-discover (entonces evitaría duplicar la métrica). Borrar opcional; mantenerlo es defensivo. |
| env `PG_EXPORTER_EXTEND_QUERY_PATH` | ruta | Flag `extend.query-path` marcado `(DEPRECATED)` pero aún cableado en v0.21.1 (`main.go` L47, L326) | D (vigilar → C futuro) | Funciona. Los comentarios en `postgres-exporter.libsonnet` y `postgres-queries.yml` siguen diciendo "v0.20.1" (desactualizados). |
| env `DATA_SOURCE_URI` (`…?sslmode=disable`), `DATA_SOURCE_USER`, `DATA_SOURCE_PASS` | — | sin default de host/usuario; lib/pq exige SSL por defecto | D | Necesarios. |
| puerto | `9187` | `DefaultAddress: ":9187"` (`main.go` L145) | — | Solo `containerPort`; no hay flag que podar. |

### valkey (`valkey/valkey:9.2.1-alpine`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| (sin config, args ni env) | — | `Cmd ["valkey-server"]`, puerto 6379 (skopeo) | — | Nada que podar. Nota aparte (no es de defaults): sin volumen, el `dump.rdb` en `/data` es efímero. |

### valkey-exporter (`docker.io/oliver006/redis_exporter:v1.99.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `REDIS_ADDR` | `redis://valkey.databases.svc.cluster.local:6379` | `redis://localhost:6379` (default conocido del exporter; no verificado en el código del tag) | D | Necesario: apunta a otro host. |

---

#### PRs sugeridas
- **[C]** couchdb: quitar `[chttpd_auth] require_valid_user` y `[httpd] enable_cors` (muertas o sombreadas) — `lib/databases/couchdb/couchdb.config.ini`.
- **[A]** couchdb: quitar `[chttpd] max_http_request_size = 4294967296` — `lib/databases/couchdb/couchdb.config.ini`.
- **[A]** couchdb-exporter: quitar env `TELEMETRY_ADDRESS` y su comentario incorrecto — `lib/databases/couchdb/couchdb-exporter.libsonnet`.
- **[A]** mariadb-exporter: quitar el mixin `defaultMode: 0644` — `lib/databases/mariadb/mariadb-exporter.libsonnet`.
- **[A]** postgres: quitar `withSuccessfulJobsHistoryLimit(3)` de los 3 CronJobs — `lib/databases/postgres/postgres.libsonnet`.
- **[A]** (opcional, cosmético) scripts: quitar `POSTGRES_PORT`/`-p` y `MYSQL_PORT`/`-P` — `lib/databases/postgres/postgres.create-user.sh`, `postgres.create-monitoring-user.sh`, `lib/databases/mariadb/mariadb.create-user.sh`, `mariadb.create-monitoring-user.sh`. Ojo: cambia el ConfigMap → los Jobs no se re-ejecutan solos salvo que cambie su spec; inocuo.
- **[A]** (opcional) postgres-exporter: quitar `master: true` y actualizar los comentarios "v0.20.1" → v0.21.1 — `lib/databases/postgres/postgres-queries.yml`, `postgres-exporter.libsonnet`.
- **[B]** (no recomendado) mariadb: quitar `PUID/PGID=1000` y re-chownear `/data/mariadb/data` a 911 — `lib/databases/mariadb/mariadb.libsonnet` + acción manual en el host; riesgo sobre datos de BD.
- **[B]** (marginal) mariadb-exporter: montar `my.cnf` en `/.my.cnf` y quitar `--config.my-cnf` — `lib/databases/mariadb/mariadb-exporter.libsonnet`.
- **[D-revisar]** couchdb: probar LiveSync sin `[httpd] WWW-Authenticate` (o moverlo a `[chttpd]`) — `couchdb.config.ini`.

## Media A: immich, invidious, jellyfin, navidrome

Fuentes consultadas (tag exacto de `lib/versions.json`):
- Immich `v3.4.2`: `server/src/dtos/config.dto.ts` (`export const defaults`), `server/src/repositories/config.repository.ts` (env), `server/src/utils/storage.ts` + `server/src/services/storage.service.ts` (media location), `machine-learning/immich_ml/config.py`; `skopeo inspect --config` de `immich-server` e `immich-machine-learning`.
- immich-exporter `241dce4`: `src/config.ts`, `src/index.ts`; skopeo.
- Invidious `v2.20261114.0`: `src/invidious/config.cr`, `src/invidious/user/preferences.cr`; skopeo.
- invidious-companion `2476628`: `src/lib/helpers/config.ts`, `docker-compose.yaml`; skopeo (Env `PORT=8282`, `SERVER_BASE_PATH=/companion`).
- Jellyfin `10.11.11`: skopeo (Env `JELLYFIN_DATA_DIR=/config`, `JELLYFIN_CACHE_DIR=/cache`, `User` vacío ⇒ root, `ExposedPorts 8096`).
- Navidrome `v0.64.2`: `conf/configuration.go`, `persistence/library_repository.go` (`StoreMusicFolder`), `server/initial_setup.go`; skopeo (Env `ND_MUSICFOLDER=/music`, `ND_DATAFOLDER=/data`, `ND_PORT=4533`); Loki (warnings de arranque y watchers de librerías).

### immich (`ghcr.io/immich-app/immich-server:v3.4.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `oauth.autoRegister` (immich.config.json) | `true` | `true` (config.dto.ts `defaults.oauth.autoRegister`) | A | Borrar sin efecto. |
| `machineLearning.enabled` | `true` | `process.env.IMMICH_MACHINE_LEARNING_ENABLED !== 'false'` ⇒ `true` (config.dto.ts; no seteamos esa env) | A | Borrar sin efecto. |
| `notifications.smtp.transport.port` | `587` | `587` (config.dto.ts) | A | Borrar sin efecto. |
| `machineLearning.urls` | `["http://immich-machine-learning.media.svc.cluster.local:3003"]` | `[IMMICH_MACHINE_LEARNING_URL \|\| 'http://immich-machine-learning:3003']` (config.dto.ts) | B | No es idéntico (FQDN vs nombre corto), pero el Service ya se llama `immich-machine-learning` y vive en el mismo namespace `media` ⇒ el default resuelve por search domain sin tocar nada nuestro. Riesgo bajo: depende de que ML siga en el mismo namespace y con ese nombre (si se borra el bloque `machineLearning` entero también desaparece `enabled`). |
| env `REDIS_DBINDEX` | `0` | `dto.REDIS_DBINDEX \|\| 0` (config.repository.ts L240) | A | Borrar sin efecto. |
| env `IMMICH_PORT` | `2283` | `dto.IMMICH_PORT \|\| 2283` (config.repository.ts L296); imagen expone `2283/tcp` | A | Borrar sin efecto. |
| env `DB_DATABASE_NAME` | (no seteada) | `immich` (config.repository.ts L276) | — | Ya aprovechamos el default; bien. |
| Puerto `metrics` 8081 | `containerPort 8081` + `u.metrics(port='8081')` | `IMMICH_API_METRICS_PORT \|\| 8081` (config.repository.ts L400) | D | Ya usamos el default (no hay env); el containerPort/anotación es necesario para el scrape. |
| env `IMMICH_CONFIG_FILE` | `/app/config/immich.json` | sin default (`configFile: dto.IMMICH_CONFIG_FILE`) | D | Obligatoria para usar fichero. |
| env `DB_HOSTNAME` / `DB_USERNAME` / `REDIS_HOSTNAME` | postgres.databases…, `immich`, valkey.databases… | `database` / `postgres` / `redis` (config.repository.ts) | D | Distintos namespaces/usuario; necesarias. |
| env `IMMICH_TELEMETRY_INCLUDE` / `IMMICH_LOG_FORMAT` | `all` / `json` | vacío / `console` | D | Deliberadas. |
| Montaje `upload` en `/usr/src/app/upload` | hostPath `/cold-data/immich/upload` | Candidatos `['/data', '/usr/src/app/upload']`, fallback `/usr/src/app/upload` (utils/storage.ts) | D (dudoso) | Ya es un default reconocido, no requiere env. Moverlo a `/data` (el default "nuevo" de la doc) **no elimina ninguna línea** y dispara `migrateFilePaths` sobre todas las rutas de assets en Postgres (storage.service.ts). No recomendado. ⚠ depende de Reorganizar el almacenamiento |
| `backup.database.enabled` | `false` | `true` | D | Deliberado (hay backups de Postgres propios). |
| `storageTemplate.enabled`, `passwordLogin.enabled`, `oauth.enabled/buttonText/issuerUrl/clientId/clientSecret`, `smtp.enabled/from/replyTo/transport.host`, `transport.ignoreCert`, `server.externalDomain` | — | difieren del default (config.dto.ts) | D | `ignoreCert: true` deliberado (smtp-relay autofirmado). |

### immich-machine-learning (`ghcr.io/immich-app/immich-machine-learning:v3.4.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `TRANSFORMERS_CACHE` | `/cache` | Env de la imagen `TRANSFORMERS_CACHE=/cache` (skopeo) | A | Borrar sin efecto. |
| env `PYTHONUNBUFFERED` | `1` | Env de la imagen `PYTHONUNBUFFERED=1` (skopeo) | A | Borrar sin efecto. Con ambas fuera desaparece el ConfigMap `mlConfigEnv` entero y el `withEnv`. |
| Montaje `/cache` | hostPath `/data/immich/ml-cache` | `MACHINE_LEARNING_CACHE_FOLDER=/cache`, `HF_HOME=/cache/hf-cache` (skopeo) | D | Ya alineado con el default. |
| Puerto 3003 | `containerPort 3003` | `immich_port: int = 3003` (immich_ml/config.py L95) | D | Ya default (no hay env). |

### immich-exporter (`eithan1231/immich-exporter:2025-05-12-commit-241dce4`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `IMMICH_HOST` | `http://immich.media.svc.cluster.local:2283` | sin default (`z.string()`, src/config.ts) | D | Obligatoria. Puerto 3000 hardcodeado (`app.listen(3000)`), ya alineado. `POLL_FREQUENCY` no seteada (default 15) — bien. |

### invidious (`quay.io/invidious/invidious:2.20261114.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| Montaje config en `/invidious/config/config.yml` | subPath del render | `config/config.yml` relativo a WorkingDir `/invidious` (config.cr L230; skopeo WorkingDir) | D | Ya usa el default (cambio reciente); sin `INVIDIOUS_CONFIG_FILE`. Correcto. |
| `db.port` | `5432` | sin default (`property port : Int32` en `DBConfig`, obligatorio) | D | No se puede quitar mientras se use `db.*` (la alternativa `database_url` no ahorra nada). |
| `check_tables` | `true` | `false` (config.cr L145) | D | Deliberado. |
| `https_only` | `true` | `nil` (config.cr L125) | D | |
| `registration_enabled` | `false` | `true` (L137) | D | |
| `default_user_preferences.locale/region/captions/autoplay/continue/save_player_pos` | `es`/`ES`/[3 idiomas]/`true`/`true`/`true` | `en-US`/`US`/`["","",""]`/`false`/`false`/`false` (config.cr L24-54) | D | Todas distintas del default. |
| `invidious_companion[0].private_url` | FQDN `…media.svc.cluster.local:8282/companion` | `URI.parse("")` (sin default útil) | D | Podría acortarse a `http://invidious-companion:8282/companion` (mismo namespace) pero no es un default. |
| `domain`, `admins`, `hmac_key`, `invidious_companion_key` | — | vacíos | D | |

### invidious-companion (`quay.io/invidious/invidious-companion:2026.11.27-2476628`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| Montaje `/var/tmp/youtubei.js` | hostPath `/data/invidious/companion-cache` | `cache.directory = CACHE_DIRECTORY \|\| "/var/tmp"` (config.ts L63); compose upstream monta `/var/tmp/youtubei.js` | D | Ya alineado con el default. |
| Puerto 8282 / base path `/companion` | containerPort 8282, URL `/companion` | Env imagen `PORT=8282`, `SERVER_BASE_PATH=/companion` (skopeo; config.ts L6/L16) | D | No seteamos env; ya default. |
| env `SERVER_SECRET_KEY` | desde secret | `""` | D | Obligatoria. |

### jellyfin (`docker.io/jellyfin/jellyfin:10.11.11`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `securityContext.supplementalGroups` | `[303, 26]` | — (el pod corre como root: imagen sin `User`, sin `runAsUser` en el spec renderizado) | C (probable) | Siendo root con `CAP_DAC_OVERRIDE` los grupos no cambian el acceso a `/dev/dri` (el acceso al device lo da el plugin `squat.ai/dri` vía cgroup). Verificar antes de borrar: probar transcodificación HW tras quitarlo (reinicio del pod). Sería D si algún día se fija `runAsUser`. |
| `securityContext.fsGroup` | `1000` | — | C (probable) | Solo afecta a hostPath/emptyDir… y el kubelet no chownea hostPath (ver AGENTS.md); el GID extra es irrelevante para root. Mismo matiz que arriba. |
| Montajes `/config`, `/cache` | hostPath `/data/jellyfin/{config,cache}` | `JELLYFIN_DATA_DIR=/config`, `JELLYFIN_CACHE_DIR=/cache` (skopeo) | D | Ya alineados con el default; no hay env de rutas. |
| Montaje `/media` | `/cold-data/media` ro | sin default (rutas de librería guardadas en la BD de Jellyfin) | D | Cambiarlo obliga a re-mapear librerías en la BD. ⚠ depende de Reorganizar el almacenamiento |
| env `JELLYFIN_PublishedServerUrl` | `https://media.danielramos.me` | sin default | D | |
| Puerto 8096 / probe `/health` | — | `ExposedPorts 8096`, `HEALTHCHECK_URL=http://localhost:8096/health` (skopeo) | D | Coinciden con la imagen; necesarios en k8s. |

### navidrome (`docker.io/deluan/navidrome:0.64.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| secret `ND_SPOTIFY_ID` | (sellado) | Opción eliminada: `removedOptions = {"Spotify.ID","Spotify.Secret"}` (configuration.go L546) | C | Confirmado en Loki (2026-12-06): `Option 'ND_SPOTIFY_ID' is not available anymore and will be ignored`. Quitar la clave del secrets.json/SealedSecret (re-sellar sin ella). |
| secret `ND_SPOTIFY_SECRET` | (sellado) | ídem | C | Ídem (warning en Loki). |
| env `ND_ENABLETRANSCODINGCONFIG` | `true` | `false` (configuration.go L985) | D | Dudoso solo en el sentido de que es una opción "de setup": suele activarse temporalmente para configurar transcodings y luego apagarse. Decisión del usuario. |
| env `ND_PROMETHEUS_ENABLED` | `true` | `false` (L1049) | D | |
| env `ND_BASEURL` | `https://music.danielramos.me` | `""` (L979) | D | |
| secrets `ND_LASTFM_APIKEY/SECRET` | (sellado) | `""` (L1081-1082) | D | |
| Montaje `/library` (sin `ND_MUSICFOLDER`) | `/cold-data/media/music/library` → `/library` | Imagen `ND_MUSICFOLDER=/music`; `StoreMusicFolder()` reescribe en cada arranque el path de la librería id 1 con `MusicFolder` (library_repository.go L137, initial_setup.go L20) | D (dudoso) | Sorpresa: Loki muestra librería 1 "Music Library" en `/music` (dir vacío de la imagen, no montado) + librerías 4 "Dani" `/library/dani` y 5 "Cris" `/library/cris` (rutas guardadas en la BD SQLite). **No** es B: montar en `/music` haría que la librería 1 abarcase dani+cris y duplicase todo. Quizá conviene borrar/ocultar la librería 1 fantasma desde la UI, pero eso no es config del repo. ⚠ depende de Reorganizar el almacenamiento |
| Montaje `/data`, puerto 4533 | — | `ND_DATAFOLDER=/data`, `ND_PORT=4533` (skopeo) | D | Ya alineados. |

#### PRs sugeridas
- [A] Immich: quitar `oauth.autoRegister`, `machineLearning.enabled`, `notifications.smtp.transport.port` de `lib/media/immich/immich.config.json` y `REDIS_DBINDEX`, `IMMICH_PORT` de `configEnv` en `lib/media/immich/immich.libsonnet`.
- [A] immich-machine-learning: eliminar `mlConfigEnv` (TRANSFORMERS_CACHE, PYTHONUNBUFFERED) y su `container.withEnv` en `lib/media/immich/immich.libsonnet`.
- [B] Immich: quitar `machineLearning.urls` (o el bloque `machineLearning` entero junto con la PR [A]) en `lib/media/immich/immich.config.json` — confiando en el default `http://immich-machine-learning:3003` resuelto en el mismo namespace.
- [C] Navidrome: quitar `ND_SPOTIFY_ID` y `ND_SPOTIFY_SECRET` de `lib/media/navidrome/navidrome.secrets.json` (re-sellando solo las claves que quedan si hace falta; el `.libsonnet` no cambia).
- [C] Jellyfin: quitar `supplementalGroups([303, 26])` y `fsGroup(1000)` en `lib/media/jellyfin/jellyfin.libsonnet`, verificando transcodificación HW tras el despliegue.

## Media B: beets, grimmory, seerr, sftpgo

Fuentes consultadas (todas a la versión exacta de `lib/versions.json`):
- beets `v2.6.1`: `beets/config_default.yaml`, `beetsplug/{convert,lastgenre/__init__,fetchart,embedart,replaygain,scrub,web/__init__}.py` (`config.add({...})`), `beets/ui/__init__.py#get_replacements`, `docs/reference/config.rst` — vía `gh api repos/beetbox/beets/contents/...?ref=v2.6.1`.
- Imagen `lscr.io/linuxserver/beets:2.6.1-ls311`: `skopeo inspect` (env `BEETSDIR=/config`, `HOME=/config`, puerto 8337) + `linuxserver/docker-beets@2.6.1-ls311` (`root/defaults/config.yaml`, `init-beets-config/run`, `svc-beets/run`, `Dockerfile`); `linuxserver/docker-baseimage-alpine@3.25` `init-adduser/run` (PUID/PGID).
- Grimmory `v3.5.1` (revisión `dfbf7566`): `backend/src/main/resources/application.yaml`, `packaging/docker/entrypoint.sh`, `Dockerfile`, `backend/build.gradle.kts` (Spring Boot 4.1.1) en `grimmory-tools/grimmory`; docs de Spring Boot (Context7 `/websites/spring_io_spring-boot`, sección Logging / Structured Logging).
- Seerr `ghcr.io/danielramosacosta/seerr:sha-d2a5a2b` (commit `d2a5a2b13e…`): `server/datasource.ts`, `server/utils/dbType.ts`, `server/utils/appDataVolume.ts`, `server/index.ts`, `Dockerfile` (FROM `node:22.23.2-alpine3.23`, `USER node:node`); `nodejs/docker-node` `22/alpine3.24/Dockerfile` (uid/gid `node` = 1000; la variante alpine3.23 ya no está en master, mismo patrón).
- SFTPGo `v2.7.6`: `sftpgo.json`, `Dockerfile.alpine`, `internal/config/config.go` (`checkOverrideDefaultSettings`, `getDefaultHTTPBinding`), `internal/dataprovider/pgsql.go` (`getPGSQLHostsAndPorts`); `skopeo inspect drakkan/sftpgo:v2.7.6-alpine` (`User: 1000:1000`).

---

### beets (`lscr.io/linuxserver/beets:2.6.1-ls311`)

Nota de origen: `beets.config.json` es casi una copia literal de la plantilla de LinuxServer (`root/defaults/config.yaml`). Esa plantilla **no** es un default efectivo aquí: montamos nuestro `config.yaml` por subPath y `cp -n` no lo pisa. El baseline real son los defaults de beets 2.6.1 + `config.add()` de cada plugin.

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `$schema` | `./beets.config.schema.json` | — (clave desconocida; beets la ignora) | C | Útil solo en el editor; acaba renderizada en el `config.yaml` del ConfigMap. Se podría quitar al renderizar (`std.objectRemoveKey(beetsConfig, '$schema')`). |
| `plugins` | `musicbrainz fetchart … web missing` | `[musicbrainz]` (config_default.yaml) | D | Al fijar la lista hay que incluir `musicbrainz` (ya está). |
| `directory` | `/music` | `~/Music` → `/config/Music` (`HOME=/config`, el usuario `abc` de LSIO tiene home `/config`) | B | ⚠ depende de Reorganizar el almacenamiento. Montar la librería en `/config/Music` eliminaría la línea, pero `library.db` guarda **rutas absolutas** `/music/...` de cada item → habría que reescribir todas las rutas en la BD. No compensa. |
| `library` | `/data/musiclibrary.blb` | `library.db`, relativo a `BEETSDIR=/config` (config_default.yaml + config.rst §BEETSDIR) | B | Montar el hostPath `/data/beets/data` en `/config` (en vez de `/data`) y renombrar en el host `musiclibrary.blb` → `library.db`. La BD no guarda su propia ruta, solo las de los temas, así que es un rename simple con el pod parado. Ojo: `init-beets-config` haría `cp -n /defaults/beets.sh /config/beets.sh` y `lsiown -R abc:abc /config` sobre el hostPath en cada arranque (PUID 1000, ya es el owner esperado); verificar que el `lsiown` no falle sobre el `config.yaml` read-only montado por subPath. |
| `statefile` | `/data/state.pickle` | `state.pickle`, relativo a `/config` (config_default.yaml) | B | Igual que `library`: desaparece si `/data/beets/data` se monta en `/config`. Sin rename (mismo nombre). |
| `art_filename` | `cover` | `cover` (config_default.yaml) | A | — |
| `threaded` | `true` | `yes` (config_default.yaml) | A | — |
| `original_date` | `false` | `no` (config_default.yaml) | A | — |
| `per_disc_numbering` | `false` | `no` (config_default.yaml) | A | — |
| `convert.auto` | `false` | `False` (convert.py `config.add`) | A | — |
| `convert.ffmpeg` | `/usr/bin/ffmpeg` | — (no se lee en convert.py 2.6.1) | C | Clave muerta heredada de la plantilla LSIO; `ffmpeg` se resuelve por `PATH`. |
| `convert.opts` | `-ab 320k -ac 2 -ar 48000` | — (clave "undocumented … backwards compatibility with < 1.3.1", convert.py L76) | D | Sigue funcionando (sobrescribe el `command` del formato), pero está deprecada sin documentar. Alternativa moderna: `convert.formats.mp3.command`. |
| `convert.max_bitrate` | `320` | `None` (convert.py) | D | — |
| `convert.threads` | `1` | `os.cpu_count()` (convert.py) | D | — |
| `paths.*` (4 entradas) | plantillas propias | `default: $albumartist/$album%aunique{}/$track $title`, etc. (config_default.yaml) | D | — |
| `import.write` | `true` | `yes` (config_default.yaml) | A | — |
| `import.copy` | `false` | `yes` | D | — |
| `import.move` | `false` | `no` | A | — |
| `import.resume` | `ask` | `ask` | A | — |
| `import.incremental` | `true` | `no` | D | — |
| `import.quiet_fallback` | `skip` | `skip` | A | — |
| `import.timid` | `false` | `no` | A | — |
| `import.log` | `/data/beet.log` | vacío (sin log) | D | Si se adopta el montaje en `/config` (ver `library`), pasaría a `/config/beet.log` o a ruta relativa — sigue siendo necesaria. |
| `lastgenre.auto` | `false` | `True` (lastgenre `config.add`) | D | — |
| `lastgenre.source` | `album` | `"album"` (lastgenre `config.add`) | A | — |
| `fetchart.auto` | `true` | `True` (fetchart `config.add`, L1337) | A | — |
| `embedart.auto` | `false` | `True` (embedart `config.add`) | D | — |
| `replaygain.auto` | `false` | `True` (replaygain `config.add`) | D | — |
| `replaygain.command` | `mp3gain` | `""` (CommandBackend `config.add`); `mp3gain` sigue en `SUPPORTED_FORMATS_BY_TOOL` | D | `backend` default ya es `command`, así que solo hace falta `command`. |
| `scrub.auto` | `true` | `True` (scrub `config.add`) | A | — |
| `replace` (mapa de 10) | mapa propio | mapa de 8 entradas (config_default.yaml) | D | `get_replacements` hace `config["replace"].get(dict)` → el mapa **sustituye** al default entero, no se fusiona; no se puede recortar a "solo lo distinto". 4 entradas son idénticas a las default (`^\.`, `[\x00-\x1f]`, `\.$`, `\s+$`), pero perderlas cambiaría el comportamiento. Observación: el nuestro **no** incluye `[\\/]`, `^\s+` ni `^-` del default (las barras igualmente las cubre `path_sep_replace: _`). |
| `web.host` | `0.0.0.0` | `127.0.0.1` (web `config.add`) | D | Necesario para el Service/probe. |
| `web.port` | `8337` | `8337` (web `config.add`) | A | `containerPort`/probe 8337 sí son necesarios (k8s). |
| env `PUID` | `1000` | `911` (baseimage `init-adduser/run`) | D | — |
| env `PGID` | `100` | `911` (baseimage `init-adduser/run`) | D | — |
| env `UMASK` | `002` | sin fuente en código (docs de LSIO indican 022) | D | Sin fuente verificada; no se puede afirmar A. |
| mount `/config/config.yaml` | subPath | `BEETSDIR=/config` | D | Correcto, ruta por defecto. |

### grimmory (`grimmory/grimmory:v3.5.1`)

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| mounts `/app/data`, `/bookdrop` | hostPath | `app.path-config: ${APP_PATH_CONFIG:/app/data}`, `app.bookdrop-folder: ${APP_BOOKDROP_FOLDER:/bookdrop}` (application.yaml) | D | Ya usan la ruta por defecto (bien, sin override). |
| mount `/books` | hostPath | `entrypoint.sh` crea `/books`; la librería se configura en la UI | D | Ruta por defecto de la imagen. |
| env `USER_ID` / `GROUP_ID` | `0` / `0` | `1000` / `1000` (`entrypoint.sh`) | B | ⚠ depende de Reorganizar el almacenamiento (`/cold-data/grimmory/*`). Corremos la app como root. Para quitar ambas variables: `sudo chown -R 1000:1000 /cold-data/grimmory/{data,books,bookdrop}` una vez (el entrypoint solo chownea el directorio raíz, no recursivo). Riesgo: ficheros existentes propiedad de root → errores de escritura si no se chownea recursivo; si otro proceso (Samba en el host, etc.) escribe en `books`/`bookdrop` con otro uid, revisar permisos. |
| env `DATABASE_URL` | `jdbc:mariadb://mariadb.databases.svc.cluster.local:3306/grimmory` | `jdbc:mariadb://${DATABASE_HOST:…mariadb}:${DATABASE_PORT:3306}/${DATABASE_NAME:booklore}?createDatabaseIfNotExist=true&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` (application.yaml) | B | Sustituir por `DATABASE_HOST: mariadb.databases.svc.cluster.local` + `DATABASE_NAME: grimmory` (el `:3306` sobra, es default). **Sorpresa**: al dar la URL completa perdemos los parámetros upstream `connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` (y `createDatabaseIfNotExist`). Hibernate tiene `jdbc.time_zone: UTC`, pero el driver no fuerza la TZ de sesión → posible desfase de timestamps con `TZ` del pod. Adoptar el default *cambia* comportamiento (para bien, probablemente); probar antes. Usar el nombre de BD por defecto `booklore` exigiría renombrar la BD → no compensa. |
| env `DATABASE_USERNAME` | `grimmory` | `root` (application.yaml) | D | — |
| env `LOGGING_CONFIG` + ConfigMap `logback-spring.xml` + mount `/config` | JSON por consola vía `JsonEncoder` | Spring Boot 4.1.1 trae structured logging nativo: `logging.structured.format.console` = `ecs`/`logstash`/`gelf` (docs Spring Boot, Logging) | B | Sustituir los 3 elementos (env, ConfigMap, volumeMount/volume) por `LOGGING_STRUCTURED_FORMAT_CONSOLE: logstash` (o `ecs`). Riesgo: cambian los nombres de campos JSON (`timestamp`→`@timestamp`, `logger`→`logger_name`…) → revisar pipelines/consultas de Loki o dashboards que parseen estos logs. Los niveles "framework noise" se mantendrían con `LOGGING_LEVEL_ORG_SPRINGFRAMEWORK=WARN`, etc. |
| logback: `<root level="${ROOT_LOG_LEVEL:-INFO}">` | INFO | `logging.level.root: ${ROOT_LOG_LEVEL:INFO}` (application.yaml) | A | Spring aplica `logging.level.*` tras cargar el XML → el nivel en el XML es redundante (la `<root>` con el appender sí hace falta mientras exista el XML). |
| logback: logger `org.booklore` `${LOG_LEVEL:-INFO}` `additivity=false` + mismo appender | INFO | `logging.level.org.booklore: ${LOG_LEVEL:INFO}` (application.yaml); con additivity normal heredaría el appender de root | A | Bloque entero redundante (mismo appender que root). |
| logback: `org.quartz.core.QuartzScheduler`, `org.quartz.simpl.SimpleThreadPool`, `org.quartz.simpl.RAMJobStore`, `org.hibernate.orm.connections.pooling` = WARN; `…InitializeUserDetailsBeanManagerConfigurer` = ERROR | idem | idénticos en `logging.level.*` de application.yaml | A | 5 líneas redundantes. |
| logback: `org.springframework*`, `org.hibernate`, `org.apache.fontbox/pdfbox` | WARN/ERROR | no definidos upstream | D | Personalización real. Nota: `org.springframework.security` y `org.springframework.web` = WARN son redundantes respecto a `org.springframework` = WARN (heredan) → A interno. |
| comentario "logback-classic 1.5.21" | — | — | — | Informativo; con Spring Boot 4.1.1 la versión de logback será otra. Irrelevante si se adopta structured logging. |
| `containerPort` 6060 / probes `/api/v1/healthcheck` | 6060 | `server.port: ${SERVER_PORT:${BOOKLORE_PORT:6060}}`; `HEALTHCHECK` del Dockerfile usa la misma ruta | D | k8s ignora el `HEALTHCHECK` de Docker; probes necesarias. |

### seerr (`ghcr.io/danielramosacosta/seerr:sha-d2a5a2b`)

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| env `DB_TYPE` | `postgres` | sqlite (`isPgsql = process.env.DB_TYPE === 'postgres'`, dbType.ts) | D | — |
| env `DB_HOST` | `postgres.databases.svc.cluster.local` | sin default (datasource.ts) | D | — |
| env `DB_PORT` | `5432` | `parseInt(process.env.DB_PORT ?? '5432')` (datasource.ts) | A | — |
| env `DB_USER` | `seerr` | sin default (datasource.ts) | D | — |
| env `DB_NAME` | `seerr` | `process.env.DB_NAME ?? 'seerr'` (datasource.ts) | A | — |
| mount `/app/config` | hostPath `/data/seerr` | `CONFIG_DIRECTORY` o `path.join(__dirname,'../../config')` = `/app/config` (appDataVolume.ts, WORKDIR `/app`) | D | Ya es la ruta por defecto. |
| `securityContext.runAsUser` / `runAsGroup` | `1000` / `1000` | imagen `USER node:node`; `node` = uid/gid 1000 (`nodejs/docker-node` alpine Dockerfile: `addgroup -g 1000 node && adduser -u 1000`) | A | Sin efecto: k8s ya usa el USER de la imagen. Solo tendría sentido si se añadiera `runAsNonRoot: true` (que exige uid numérico). Riesgo nulo al quitarlo, salvo que el fork cambie de base. |
| `containerPort` 5055 / probe | 5055 | `Number(process.env.PORT) \|\| 5055` (server/index.ts) | D | Necesario en k8s. |

### sftpgo (`docker.io/drakkan/sftpgo:v2.7.6-alpine`)

Nota estructural: montamos nuestro `sftpgo.json` por subPath en `/etc/sftpgo/sftpgo.json`, **sustituyendo** el que trae la imagen. El `Dockerfile.alpine` parchea ese fichero con `sed` (`users_base_dir: "/srv/sftpgo/data"`, `backups_path: "/srv/sftpgo/backups"`); al reemplazarlo perdemos esos dos valores y vuelven a los defaults del código (`""` y `backups` relativo al config dir). Si los usuarios tienen `home_dir` explícito en la BD no hay impacto, pero conviene saberlo. Alternativa: no montar fichero y pasar toda la config por `SFTPGO_*` env (la imagen conserva su `sftpgo.json` parcheado).

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `$schema` | `./sftpgo.config.schema.json` | — (viper ignora claves desconocidas) | C | Útil en el editor; va tal cual al ConfigMap por `importstr`. Para quitarlo habría que `std.parseJson` + `std.objectRemoveKey` + `std.manifestJsonEx`. |
| `data_provider.driver` | `postgresql` | `sqlite` (sftpgo.json) | D | — |
| `data_provider.name` | `sftpgo` | `sftpgo.db` | D | — |
| `data_provider.host` | `postgres.databases.svc.cluster.local` | `""` | D | — |
| `data_provider.port` | `5432` | `0` → `getPGSQLHostsAndPorts` lo convierte en `"5432"` (pgsql.go L298-301) | A | — |
| `data_provider.username` | `sftpgo` | `""` | D | — |
| `httpd.bindings[0].port` | `8080` | `8080` (sftpgo.json; `defaultHTTPDBinding`) | A | Viper/mapstructure fusiona el binding 0 del fichero sobre el default (comentario explícito en `checkOverrideDefaultSettings`: "for slices … the values are merged"). Confianza media: probar que el pod sigue escuchando en 8080 tras quitarlo. |
| `httpd.bindings[0].enabled_login_methods` | `3` | `0` (todos) | D | Solo OIDC (admin + cliente). |
| `httpd.bindings[0].render_openapi` | `false` | `true` | D | — |
| `…oidc.config_url` / `redirect_base_url` | URLs propias | `""` | D | — |
| `…oidc.username_field` | `username` | `""` | D | — |
| `…oidc.scopes` | `openid profile email sftpgo` | `openid profile email` | D | Al definir `scopes` el código anula el default (no fusiona); hay que repetir los 3 base. |
| `…oidc.role_field` | `sftpgo_role` | `""` | D | — |
| `…oidc.debug` | `true` | `false` (sftpgo.json) | D | Dudoso: modo debug OIDC activo en producción (loguea claims/tokens del IdP). Probablemente resto de una depuración → candidato a eliminar (volver al default), no por redundante sino por indeseable. |
| `telemetry.bind_port` | `9219` | `0` (deshabilitado) | D | Puerto arbitrario; no hay default "activo" al que adaptarse. |
| `telemetry.bind_address` | `0.0.0.0` | `127.0.0.1` | D | Necesario para el scrape. |
| env `SFTPGO_HTTPD__BINDINGS__0__OIDC__CLIENT_ID` (sealed) | sellado | `""` | D | Según la convención en curso (client_id legible, no secreto) podría pasar a `sftpgo.config.json` en claro; no es tema de defaults. |
| `securityContext.runAsUser/Group/fsGroup` | `0` / `0` / `0` | imagen `USER 1000:1000` (skopeo; Dockerfile.alpine `adduser -u 1000`) | ~~B~~ D | **Corrección (2026-12-08):** root es necesario. Cada usuario de SFTPGo tiene su propio uid en el host (1000–1004) y Samba escribe con `force user`; SFTPGo hace `chown` de cada subida a ese uid (`vfs.SetPathPermissions`), así que un `chown -R 1000:1000` rompería el acceso por Samba. Aplicado en su lugar: capacidades recortadas a `CHOWN`/`DAC_OVERRIDE`/`FOWNER` (ver Estado de aplicación). Texto original: ⚠ depende de Reorganizar el almacenamiento (`/cold-data/sftpgo/data`). Para correr con el usuario de la imagen y borrar las 3 líneas: `sudo chown -R 1000:1000 /cold-data/sftpgo/data`. Riesgo: si los home dirs de los usuarios SFTPGo apuntan fuera de `/srv/sftpgo` o a datos compartidos con otros procesos/Samba con otro owner, se rompería la escritura; `fsGroup` no aplica a hostPath. Revisar `home_dir` de los usuarios en la BD antes. |
| mount `/srv/sftpgo` | hostPath | imagen crea `/srv/sftpgo/{data,backups}` y su config apunta ahí | D | Coherente con la imagen (pero ver nota estructural: nuestro config ya no apunta `users_base_dir` ahí). |

---

#### PRs sugeridas

- [A] seerr: quitar `DB_PORT`, `DB_NAME` y `securityContext.runAsUser/runAsGroup` — `lib/media/seerr/seerr.libsonnet`.
- [A] sftpgo: quitar `data_provider.port` y `httpd.bindings[0].port` (verificar que sigue en 8080) — `lib/media/sftpgo/sftpgo.config.json`.
- [A] beets: quitar `art_filename`, `threaded`, `original_date`, `per_disc_numbering`, `convert.auto`, `import.{write,move,resume,quiet_fallback,timid}`, `lastgenre.source`, `fetchart` (bloque entero), `scrub` (bloque entero), `web.port` — `lib/media/beets/beets.config.json`.
- [A] grimmory: quitar del logback los niveles ya definidos en `application.yaml` (root level, logger `org.booklore`, 4 quartz/hibernate pooling, `InitializeUserDetailsBeanManagerConfigurer`) y los sub-loggers `org.springframework.{security,web}` — `lib/media/grimmory/grimmory.logback-spring.xml` (o se vuelve innecesario con la PR [B] de structured logging).
- [C] beets: quitar `convert.ffmpeg`; no emitir `$schema` en el config renderizado — `lib/media/beets/beets.config.json`, `lib/media/beets/beets.libsonnet`.
- [C] sftpgo: no emitir `$schema` en el `sftpgo.json` renderizado — `lib/media/sftpgo/sftpgo.libsonnet`.
- [B] grimmory: `DATABASE_URL` → `DATABASE_HOST` + `DATABASE_NAME` para recuperar los parámetros TZ upstream (probar timestamps) — `lib/media/grimmory/grimmory.libsonnet`.
- [B] grimmory: sustituir `LOGGING_CONFIG` + ConfigMap logback + mount por `LOGGING_STRUCTURED_FORMAT_CONSOLE` (revisar parseo en Loki) — `lib/media/grimmory/grimmory.libsonnet`, borrar `lib/media/grimmory/grimmory.logback-spring.xml`.
- [B] beets: montar `/data/beets/data` en `/config` y renombrar `musiclibrary.blb` → `library.db` en el host; quitar `library` y `statefile` — `lib/media/beets/beets.libsonnet`, `lib/media/beets/beets.config.json` (+ paso manual en el NAS con el pod parado).
- [B] ⚠ depende de Reorganizar el almacenamiento — grimmory: quitar `USER_ID`/`GROUP_ID` tras `chown -R 1000:1000 /cold-data/grimmory/*` — `lib/media/grimmory/grimmory.libsonnet`.
- ~~[B] ⚠ depende de Reorganizar el almacenamiento — sftpgo: quitar `runAsUser/runAsGroup/fsGroup: 0`~~ (descartado: root necesario, ver la fila) tras `chown -R 1000:1000 /cold-data/sftpgo/data` (revisar `home_dir` de usuarios) — `lib/media/sftpgo/sftpgo.libsonnet`.
- (No-default, a valorar aparte) sftpgo: `oidc.debug: true` → quitar — `lib/media/sftpgo/sftpgo.config.json`.

## Monitorización: grafana, loki, promtail, victoriametrics

Fuentes usadas: `skopeo inspect --config` de cada imagen exacta; código/documentación upstream en el tag exacto vía `gh api` (Grafana `v13.0.2`, Loki `v3.7.11`, Promtail = repo loki `v3.6.11`, VictoriaMetrics `v1.156.0`, plugin `victoriametrics-datasource` HEAD de `main`). Render comprobado con `tk eval environments/monitoring`.

### grafana (`docker.io/grafana/grafana-oss:13.0.2`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `GF_DATABASE_NAME` | `grafana` | `name = grafana` (`conf/defaults.ini@v13.0.2`, `[database]`) | A | Ninguno. |
| `GF_EXPLORE_ENABLED` | `true` | `enabled = true` (`defaults.ini`, `[explore]`) | A | Ninguno. |
| `GF_AUTH_GENERIC_OAUTH_ICON` | `signin` | `icon = signin` (`defaults.ini`, `[auth.generic_oauth]`) | A | Ninguno. |
| `GF_AUTH_GENERIC_OAUTH_EMPTY_SCOPES` | `false` | `empty_scopes = false` (`defaults.ini`, `[auth.generic_oauth]`) | A | Ninguno. |
| `access: proxy` (ambos datasources) | `proxy` | Si `access` está vacío se pone `proxy` (`pkg/services/provisioning/datasources/config_reader.go@v13.0.2`, `validateAccessAndOrgID`) | A | Ninguno. |
| Loki DS `jsonData.maxLines` | `1000` | `DEFAULT_MAX_LINES = 1000`, se usa si `maxLines` no está definido (`public/app/plugins/datasource/loki/datasource.ts@v13.0.2` L110/L168) | A | Ninguno. |
| `GF_PATHS_PROVISIONING` + montajes en `/usr/share/grafana/conf/provisioning/datasources/*.yaml` | `/usr/share/grafana/conf/provisioning` | La imagen fija `GF_PATHS_PROVISIONING=/etc/grafana/provisioning` (skopeo, Env) | B | Montando los 2 ConfigMaps en `/etc/grafana/provisioning/datasources/` se puede borrar la env. Riesgo bajo: los datasources se emparejan por `name` y conservan el `uid` que ya está en la BD de Postgres (el MCP usa `P8E80F9AEF21F6940` para Loki). Solo reinicia el pod. |
| `GF_INSTALL_PLUGINS` | `victoriametrics-metrics-datasource` | Obsoleta: `run.sh@v13.0.2` L67 avisa "GF_INSTALL_PLUGINS is deprecated. Use GF_PLUGINS_PREINSTALL or GF_PLUGINS_PREINSTALL_SYNC"; `setting_plugins.go` la convierte a `preinstall_sync` | C | Sigue funcionando gracias a esa conversión. El cambio es renombrarla a `GF_PLUGINS_PREINSTALL_SYNC` (mismo comportamiento). Nota: la versión del plugin no está fijada (`id` sin `@versión`). |
| VictoriaMetrics DS `jsonData.maxLines` | `1000` | El plugin no tiene esa opción: `grep maxLines` en `VictoriaMetrics/victoriametrics-datasource` (src+pkg) no da ningún resultado | C | Sin efecto, probablemente copiada del DS de Loki. Se puede borrar sin riesgo. |
| `prune: true` (ambos ficheros) | `true` | Opcional; la doc la presenta como opt-in (`docs/.../provisioning/index.md@v13.0.2` L97-98) | D | Necesaria para borrar DS retirados. |
| `jsonData.timeout` (ambos) | `60` | Sin definir se usa `dataproxy.timeout` (provisioning doc L204) | D | Valor elegido a propósito. |
| `GF_LOG_MODE` | `console` | `mode = console file` (`defaults.ini` `[log]`) | D | No es redundante: evita escribir logs en fichero. |
| `GF_DATABASE_USER` | `grafana` | `user = root` | D | — |

### loki (`docker.io/grafana/loki:3.7.11`)
El ConfigMap se monta en `/etc/loki/local-config.yaml`, que es la ruta del `Cmd` por defecto de la imagen (`-config.file=/etc/loki/local-config.yaml`, skopeo). Bien: no hacen falta `args`. Pero el fichero **sustituye** al de la imagen, así que los defaults que valen son los del binario (`docs/sources/shared/configuration.md@v3.7.11`) y no los de `cmd/loki/loki-local-config.yaml`. Nuestro fichero es casi una copia de ese `loki-local-config.yaml` (diff: log_level, rutas /tmp→/var/lib, retention_period, fecha del schema, ruler comentado).

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `server.http_listen_port` | `3100` | `default = 3100` (configuration.md L6288) | A | Ninguno. |
| `query_range.results_cache.cache.embedded_cache.enabled` | `true` | `applyEmbeddedCacheConfig` lo activa solo si no hay otra caché configurada (`pkg/loki/config_wrapper.go@v3.7.11` L741-750) | A | Ninguno. |
| `query_range.results_cache.cache.embedded_cache.max_size_mb` | `100` | `default = 100` (configuration.md L2572) | A | Con esta y la anterior sobra todo el bloque `query_range`. Ojo: `query_range.cache_results` vale `false` por defecto (L5531), así que esta caché de resultados quizá ni se use. No lo he verificado en runtime. |
| `server.grpc_listen_port` | `9096` | `default = 9095` (L6304) | B | Al borrarla pasa a 9095. El gRPC solo se usa dentro del proceso (single binary, `instance_addr: 127.0.0.1`) y el Service solo expone 3100. Riesgo casi nulo, reinicia Loki. |
| `limits_config.retention_period` | `168h` | `0s`, y además "only applies if retention_enabled is true in the compactor config" (L4716-4721); `compactor.retention_enabled` `default = false` (L2878) | C | **Sin efecto**: no hay bloque `compactor`. Comprobado vía MCP: `query_loki_stats {namespace="monitoring"}` del 2026-10-01 devuelve 147 chunks / 208 MB (más de 2 meses, muy por encima de 7d). Arreglarlo no es borrar la línea: hay que activar `compactor.retention_enabled: true` + `delete_request_store: filesystem` (es un cambio de comportamiento y se borrarán datos de más de 7d), o quitar la línea y aceptar retención infinita. Decisión del usuario. |
| `securityContext.fsGroup: 10001` + `fsGroupChangePolicy: OnRootMismatch` | — | `fsGroup` no se aplica a hostPath (el kubelet no lo chownea). Fuente: AGENTS.md del repo, que remite a la doc de K8s "Configure a Security Context"; la imagen ya corre como `User 10001` (skopeo) | C | El único volumen con datos es hostPath `/data/loki/data`. Para el ConfigMap no hace falta (es world-readable). Se puede borrar. Antes conviene confirmar que el dir del host ya pertenece a 10001. |
| Bloques comentados (`# ruler:`, `#analytics:` + 9 líneas de comentario de upstream) | comentarios | — | C | Ruido copiado del sample. No tiene efecto. |
| `common.instance_addr` | `127.0.0.1` | `""` → autodetección por interfaz (L2842; `appendLoopbackInterface` en config_wrapper) | D (dudosa) | Copiada del sample de upstream. Probablemente innecesaria en single binary, pero quitarla cambia la dirección del ring. No la recomiendo. |
| `server.grpc_server_max_concurrent_streams` | `1000` | `100` (L6435) | D (dudosa) | Viene del sample de upstream. No consta que haga falta. |
| `common.storage.filesystem.rules_directory` | `/var/lib/loki/rules` | `""` (L2667) | D (dudosa) | No hay reglas de ruler. Pero `applyStorageConfig` usa el bloque filesystem completo para configurar el ruler, así que la mantendría. |
| `common.ring.kvstore.store: inmemory`, `replication_factor: 1`, `auth_enabled: false`, `path_prefix`, `chunks_directory`, `schema_config`, `pattern_ingester.*`, `metric_aggregation_enabled`, `frontend.encoding`, `log_level` | — | Todos difieren del default (consul / 3 / true / "" / "" / — / false / false / json / info) | D | `schema_config` no se toca porque contiene datos. |

### promtail (`docker.io/grafana/promtail:3.6.11`)
⚠ Promtail está obsoleto: "LTS through February 28, 2026… End-of-Life on March 2, 2026" (`docs/sources/shared/promtail-deprecation.md@v3.6.11`). Hoy es 2026-12-08, así que ya está en EOL y lo que toca es migrar a Alloy, no pulir su configuración.

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `clients[0].timeout` | `10s` | `default = 10s` (`docs/sources/send-data/promtail/configuration.md@v3.6.11` L352) | A | Ninguno. |
| `target_config.sync_period` | `10s` | `10*time.Second` (`clients/pkg/promtail/targets/file/filetarget.go@v3.6.11` L39) | A | Se puede borrar el bloque `target_config` entero. |
| `action: replace` explícito (6 reglas en `kubernetes-pods`) | `replace` | `action default = replace` (configuration.md L1563) | A | Solo es ruido. |
| `securityContext.runAsUser: 0` / `runAsGroup: 0` | `0` | La imagen no define `User` → root (skopeo `User: null`) | A | `privileged` y `readOnlyRootFilesystem` sí hacen falta. |
| `args: -config.file=/etc/promtail/promtail.yaml` | — | La imagen trae `Cmd: -config.file=/etc/promtail/config.yml` (skopeo) | B | Si la clave del ConfigMap pasa de `promtail.yaml` a `config.yml`, sobran los `args`. Riesgo nulo, solo cambia el nombre del ConfigMap (`promtail-yaml`→`config-yml`). |
| Montaje del host `/var/log` en `/host/var/log` → `positions.filename: /host/var/log/positions.yaml`, `journal.path: /host/var/log/journal`, prefijo `/host` en `__path__` (pods y samba) | `/host/var/log/...` | `positions.filename` `default = "/var/log/positions.yaml"` (L363); `journal.path` vacío usa `/var/log/journal` y `/run/log/journal` (L877-879) | B | Si se monta en `/var/log`, se pueden borrar `positions.filename` y `journal.path`, y quitar `/host` de los `__path__`. **Riesgo**: las claves del positions file son rutas absolutas. Al cambiarlas, Promtail relee desde el principio todos los logs de pods y de samba que haya en disco → duplicados/ráfaga contra Loki (y posibles rechazos por rate limit). Hacerlo junto con la migración a Alloy, que también reinicia las posiciones. |
| `env HOSTNAME` desde `spec.nodeName` | — | `hostname()` lee `$HOSTNAME`; si no existe usa `os.Hostname()` = nombre del pod, y se usa como field selector `spec.nodeName` del SD de pods (`filetargetmanager.go@v3.6.11` L94-128, L508) | D | **Necesaria**: sin ella no se descubre ningún pod. |
| `server.http_listen_port: 9080` / `grpc_listen_port: 0` | — | `80` / `9095` (L178/L184) | D | Las probes y la anotación de scrape usan el 9080. |
| `clients[0].batchwait/batchsize/backoff_config.*` | 200ms / 131072 / 250ms-5s-20 | 1s / 1048576 / 500ms-5m-10 (L249-331) | D | Tuning a propósito. |
| `journal.max_age` | `24h` | `7h` (L854) | D | — |

### victoriametrics (`victoriametrics/victoria-metrics:v1.156.0-enterprise`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `-storageDataPath=/victoria-metrics-data` | `/victoria-metrics-data` | `flag.String("storageDataPath", "victoria-metrics-data", …)` (`app/vmstorage/main.go@v1.156.0` L29); la ruta es relativa al `WorkingDir: /` de la imagen (skopeo) → `/victoria-metrics-data` | A | Resuelve exactamente al mismo directorio y el montaje ya está ahí. Riesgo nulo mientras no cambie el `workingDir` (la versión enterprise usa el mismo flag que la OSS; el código enterprise no es público, así que lo he verificado en el tag OSS). |
| `action: replace` explícito en el scrape config (4 en `kubernetes-pods` y 5 en `kubernetes-service-endpoints`) | `replace` | Default de relabel `action: replace` (doc de relabeling de Prometheus/VM; el mismo default está en la doc de Promtail L1563) | A | Solo es ruido. |
| `-promscrape.config`, `-retentionPeriod=100y` (default `1M`, main.go L30), `-downsampling.period` ×2, `-licenseFile` | — | Sin default equivalente | D | — |
| `global.scrape_interval: 30s` | `30s` | `defaultScrapeInterval = time.Minute` (`lib/promscrape/config.go@v1.156.0` L1423) | D | — |
| `regex: (.+)` en reglas de `__metrics_path__`/`kubernetes_node_name` | `(.+)` | default `(.*)` | D | No es redundante: con `(.+)` se salta la regla si la anotación está vacía. |
| `scheme: https` + `tls_config` + `bearer_token_file` (apiservers/nodes/cadvisor) | — | `scheme` default `http` | D | Necesarios para scrapear el apiserver. |

#### PRs sugeridas
- [A] grafana: quitar `GF_DATABASE_NAME`, `GF_EXPLORE_ENABLED`, `GF_AUTH_GENERIC_OAUTH_ICON`, `GF_AUTH_GENERIC_OAUTH_EMPTY_SCOPES`, `access: proxy` y `maxLines` del DS Loki — `lib/monitoring/grafana/grafana.libsonnet`, `grafana.datasource.loki.yml`, `grafana.datasource.victoriametrics.yml`.
- [C] grafana: borrar `jsonData.maxLines` del DS VictoriaMetrics y renombrar `GF_INSTALL_PLUGINS` → `GF_PLUGINS_PREINSTALL_SYNC` — `grafana.libsonnet`, `grafana.datasource.victoriametrics.yml`.
- [B] grafana: montar los datasources en `/etc/grafana/provisioning/datasources` y borrar `GF_PATHS_PROVISIONING` — `grafana.libsonnet`.
- [A] loki: quitar `server.http_listen_port` y el bloque `query_range` — `lib/monitoring/loki/loki.config.yml`.
- [C] loki: quitar `fsGroup`/`fsGroupChangePolicy` y los bloques comentados — `loki.libsonnet`, `loki.config.yml`.
- [C→decisión] loki: `retention_period` no hace nada. Activar retención en el compactor (`compactor.retention_enabled` + `delete_request_store`) o quitar la línea — `loki.config.yml`. Requiere decisión: borra datos de más de 7d.
- [B] loki: quitar `server.grpc_listen_port: 9096` (pasa a 9095) — `loki.config.yml`.
- [A] promtail: quitar `clients[0].timeout`, `target_config`, los `action: replace` y `runAsUser/runAsGroup: 0` — `lib/monitoring/promtail/promtail.config.yml`, `promtail.libsonnet`.
- [B] promtail: renombrar la clave del ConfigMap a `config.yml` y quitar `args` — `promtail.libsonnet`. (El cambio de `/host/var/log` → `/var/log` es mejor posponerlo a la migración a Alloy por la relectura de logs.)
- [A] victoriametrics: quitar `-storageDataPath` y los 9 `action: replace` — `lib/monitoring/victoriametrics/victoriametrics.libsonnet`, `victoriametrics.yml`.

## Exporters

Fuentes descargadas en `scratchpad/defaults-audit/src09/` (gh api `contents?ref=<tag>` exacto de `lib/versions.json`).
No hay otros `*-exporter.libsonnet` bajo `lib/monitoring/` además de los listados.

### blackbox-exporter (`quay.io/prometheus/blackbox-exporter:v0.29.1`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| Montaje config en `/etc/blackbox_exporter/config.yml` (sin `args`) | `/etc/blackbox_exporter` + subPath `config.yml` | CMD `--config.file=/etc/blackbox_exporter/config.yml` (Dockerfile@v0.29.1 L23) | D | Ya adaptado al default de la imagen: no hay flag que quitar. Correcto. |
| Puerto 9115 / probe `/-/healthy` | 9115 | `webflag.AddFlags(..., ":9115")` (main.go L61) | D | No hay flag `--web.listen-address`; solo se declara el containerPort (necesario para el Service). |
| `http_reachable.http.fail_if_not_ssl` | `false` | `false` (CONFIGURATION.md L128; campo bool sin valor en `DefaultHTTPProbe`, config.go L56) | **A** | Borrar la línea y el comentario "fail_if_not_ssl: false". Sin riesgo. |
| `http_reachable.http.preferred_ip_protocol` | `ip4` | `ip6` (CONFIGURATION.md L210) | D | Necesario. |
| `http_reachable.http.ip_protocol_fallback` | `false` | `true` (config.go L57) | D | Necesario para no caer a IPv6. |
| `http_reachable.http.follow_redirects` | `false` | `true` (CONFIGURATION.md L122) | D | Intencional (se mide la respuesta directa). |
| `http_reachable.http.valid_status_codes` | lista 2xx..5xx | `2xx` (config.go L303 / CONFIGURATION.md L79) | D | Necesario por semántica de reachability. |
| `dns.dns.preferred_ip_protocol` | `ip4` | `ip6` (CONFIGURATION.md L320) | D | Necesario. |
| `dns.dns.ip_protocol_fallback` | `false` | `true` (config.go L81) | D | Necesario. |
| `dns.dns.query_name` | `cloudflare.com` | sin default, obligatorio (config.go: "query name must be set") | D | — |
| `dns.dns.query_type` | `A` | `ANY` (CONFIGURATION.md L337) | D | Necesario (ANY suele rechazarse). |

### kube-state-metrics (`registry.k8s.io/kube-state-metrics/kube-state-metrics:v2.20.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| Puerto 8080 (sin `args`) | 8080 | ENTRYPOINT `--port=8080 --telemetry-port=8081` (Dockerfile@v2.20.0 L16); `--port` default 8080 (docs/developer/cli-arguments.md L75) | D | Sin flags redundantes. `u.metrics('8080')` necesario para el scrape. |
| ClusterRole: `''/serviceaccounts`, `''/endpoints`, `rbac.authorization.k8s.io/*` | list/watch | No están en `--resources` por defecto (cli-arguments.md L76), pero sí en el `examples/standard/cluster-role.yaml@v2.20.0` | D (dudoso) | Inofensivo; son permisos para recursos opt-in. Se mantiene igual que upstream. |
| ClusterRole: `tokenreviews`/`subjectaccessreviews` create | create | Solo se usan con `--auth-filter` (default false, cli L44); upstream los incluye | D (dudoso) | Podrían quitarse, pero diverge de upstream. |
| ClusterRole: **faltan** `discovery.k8s.io/endpointslices`, `admissionregistration.k8s.io/{mutating,validating}admissionpolicies(+bindings)`, `networking.k8s.io/ingressclasses` | ausentes | Son recursos **habilitados por defecto** en v2.20.0 (cli L76) y están en el cluster-role upstream | — (hallazgo) | **Confirmado en Loki**: errores continuos `Failed to watch ... forbidden` para EndpointSlice, Mutating/ValidatingAdmissionPolicy(+Binding). No es redundancia: el RBAC está desfasado respecto a los defaults. Arreglo: alinear con el cluster-role upstream. |
| `automountServiceAccountToken: true` | true | Default de Kubernetes = true salvo que el SA lo desactive (no verificado en `u.rbac`) | sin fuente | Si el SA de `u.rbac` no pone `automountServiceAccountToken: false`, la línea sería redundante; comprobar antes de borrar. |

### node-exporter (`quay.io/prometheus/node-exporter:v1.13.1`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `--collector.netdev` | habilitado | Habilitado por defecto (README@v1.13.1 "Enabled by default", L157) | **A** | Borrar. Sin riesgo (métricas idénticas). |
| `--collector.netstat` | habilitado | Habilitado por defecto (README L159) | **A** | Borrar. |
| `--collector.netclass` | habilitado | Habilitado por defecto (README L156) | **A** | Borrar. |
| `--path.rootfs=/host` | `/host` | `/` (collector/paths.go L27) | D | Necesario (patrón oficial README "Docker": `-v /:/host` + `--path.rootfs=/host`). |
| `--path.procfs=/host/proc` + volumen `proc` (`/proc`→`/host/proc`) | `/host/proc` | `/proc` (paths.go L25, `procfs.DefaultMountPoint`) | B (dudoso) | El README oficial solo monta `/` y pasa `--path.rootfs`; con `hostPID: true` + `hostNetwork: true` el `/proc` del contenedor ya refleja el host, así que se podrían quitar flag + volumen. Riesgo: métricas de `/proc` dependientes de namespace (mounts, filefd) podrían cambiar; validar comparando series antes/después. Dashboards no afectados (mismos nombres de métrica). |
| `--path.sysfs=/host/sys` + volumen `sys` | `/host/sys` | `/sys` (paths.go L26) | B (dudoso) | Igual que procfs; `/sys` del contenedor con hostNetwork ve las interfaces del host, pero no es 100% equivalente (p. ej. cgroups, `/sys/class/hwmon` sí son globales). Riesgo bajo-medio; validar `node_network_*`, `node_hwmon_*`. |
| Volúmenes `proc`/`sys` separados aunque `/` ya se monta en `/host` | 3 montajes | sin fuente (depende de si el runtime hace rbind del hostPath) | sin fuente | Si el hostPath `/` se monta recursivo, `/host/proc` y `/host/sys` ya existirían y los dos volúmenes extra sobrarían manteniendo los flags. No verificado. Nota: README recomienda `rslave` (en k8s `mountPropagation: HostToContainer`), no configurado. |
| Puerto 9100 | 9100 | `:9100` (EXPOSE 9100, Dockerfile L19) | D | Sin flag `--web.listen-address`; nada que quitar. |

### nut-exporter (`ghcr.io/druggeri/nut_exporter:3.3.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `hostNetwork: true` (sin `--nut.server`) | — | `--nut.server` default `127.0.0.1`, port `3493` (nut_exporter.go L25-31) | D | Ya adaptado al default: upsd corre en el host y se alcanza por 127.0.0.1. |
| `--nut.username=monuser` | `monuser` | sin default (nut_exporter.go L33-35) | D | Necesario. Podría ir como env `NUT_EXPORTER_USERNAME` junto a la password, pero es estilo, no default. |
| env `NUT_EXPORTER_PASSWORD` (SealedSecret) | — | solo por env (L180) | D | — |
| `dnsPolicy: ClusterFirstWithHostNet` | — | (k8s) con hostNetwork el default `ClusterFirst` cae a DNS del host | D (dudoso) | El exporter solo conecta a 127.0.0.1, no necesita DNS de clúster → probablemente eliminable. Riesgo nulo para el scrape. |
| Puerto 9199, path `/ups_metrics` | 9199 | `:9199` (L62), `/ups_metrics` (L66) | D | Sin flags; job `nut-salicru` en victoriametrics.yml usa `:9199` + `/ups_metrics` = defaults. |
| Probe tcp 9199 | — | — | D | — |

### smartctl-exporter (`quay.io/prometheuscommunity/smartctl-exporter:v0.15.0`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| Puerto 9633 (sin `args`) | 9633 | `:9633` (main.go L230; EXPOSE 9633) | D | Sin flags redundantes. |
| `runAsUser: 0` / `runAsGroup: 0` + `privileged` | root | imagen `USER nobody` (Dockerfile L13) | D | Necesario para leer `/dev/*` con smartctl. |
| Montaje `/run/udev` | ro | sin uso en el exporter (no hay flag udev en main.go) | sin fuente | Lo usaría smartctl para nombres; no verificado si hace falta. No clasificar. |

### scraparr (`ghcr.io/thecfu/scraparr:3.2.1`)
| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `LIDARR_DETAILED` | `'false'` | `False` (`config.get('detailed', False)`, src/scraparr/connectors/module.py L29@v3.2.1; docs/configuration.md L84) | **A** | Borrar línea + comentario. Riesgo: si una versión futura cambia el default a true volvería el consumo de CPU; quizá merece conservarse con comentario como "pin" defensivo. |
| `*_INTERVAL` (`300` ×4) | 300 | 30 (module.py L30; docs L83) | D | Intencional. |
| `*_URL` ×4 | URLs internas | obligatorio (config_loader.py L216 "missing 'url'") | D | — |
| Puerto 7100 / probe `/metrics` | 7100 | 7100 (README L178 "default port") | D | Sin flag; nada que quitar. |

#### PRs sugeridas
- [A] node-exporter: quitar `--collector.netdev`, `--collector.netstat`, `--collector.netclass` — `lib/monitoring/node-exporter/node-exporter.libsonnet`.
- [A] blackbox-exporter: quitar `fail_if_not_ssl: false` (y su mención en el comentario) — `lib/monitoring/blackbox-exporter/blackbox-exporter.config.yml`.
- [A] scraparr: quitar `LIDARR_DETAILED: 'false'` (o conservarlo deliberadamente como pin) — `lib/monitoring/scraparr/scraparr.libsonnet`.
- [B] node-exporter: probar a eliminar `--path.procfs/--path.sysfs` + volúmenes `proc`/`sys` (patrón oficial: solo `/`→`/host` + `--path.rootfs`), validando series antes/después — `lib/monitoring/node-exporter/node-exporter.libsonnet`.
- (fuera de alcance, pero real) kube-state-metrics: alinear ClusterRole con upstream v2.20.0 (añadir endpointslices, admission policies(+bindings), ingressclasses) — errores `forbidden` constantes en Loki — `lib/monitoring/kube-state-metrics/kube-state-metrics.libsonnet`.
- (dudoso) nut-exporter: quitar `dnsPolicy: ClusterFirstWithHostNet` — `lib/monitoring/nut-exporter/nut-exporter.libsonnet`.

## Charts de Helm

Método: comparación clave a clave con `charts/<chart>/values.yaml` (versión vendorizada) y verificación por render con `helm template` en el scratchpad (`defaults-audit/helm/`): "chart sin valores" vs "chart con solo los candidatos A/C" → **salida idéntica** en traefik, crowdsec, reloader y argocd. Para config de app: fuentes upstream en el tag de appVersion vía `gh api`.

### traefik (chart `traefik@39.0.5`, app `v3.6.10`)

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `persistence.enabled` | `false` | `false` (`charts/traefik/values.yaml:1078`) | A | Render idéntico sin ella. |
| `persistence.name` / `persistence.path` | `unused-data` / `/var/unused` | `data` / `/data` (`values.yaml:1079,1085`); el chart siempre crea ese volumen (emptyDir si `enabled:false`, `templates/_podtemplate.tpl:155-156,975-980`) | B | Solo existen para no chocar con nuestro hostPath `data`→`/data`. Si montamos el hostPath `/data/traefik` en otra ruta (p.ej. volumen `acme` en `/acme`) y ponemos `acme.storage=/acme/acme.json`, desaparece el bloque `persistence` entero y el emptyDir `data` en `/data` queda sin usar. Riesgo: cambia la ruta de `acme.storage`; el fichero en el host es el mismo, pero si se equivoca la ruta Traefik re-emite el wildcard (rate-limit LE). Reinicio de Traefik = corte breve de todo el ingress. |
| `ports.metrics.port` | `9100` | `9100` (`values.yaml:980`) | A | |
| `ports.metrics.expose.default` | `false` | `false` (`values.yaml:985`) | A | Con lo anterior, el bloque `ports.metrics` entero sobra. |
| `ports.websecure.http.tls.enabled` | `true` | `true` (`values.yaml:935`) | A | El bloque `ports.websecure` entero sobra. |
| `metrics.prometheus.entryPoint` | `metrics` | `metrics` (`values.yaml:571`) | A | El bloque `metrics` entero sobra. |
| `logs.general.level` | `INFO` | `"INFO"` (`values.yaml:443`) | A | `logs.access.{enabled,format}` sí son no-default (D). |
| `providers.kubernetesCRD.enabled` | `true` | `true` (`values.yaml:295`) | A | |
| `providers.kubernetesCRD.allowEmptyServices` | `true` | `true` (`values.yaml:301`) | A | `allowCrossNamespace: true` sí es no-default (`values.yaml:297` = false) → D (middlewares de `system` referenciados desde otros namespaces). |
| `providers.kubernetesIngress.enabled` | `true` | `true` (`values.yaml:314`) | A | |
| `providers.kubernetesIngress.allowEmptyServices` | `true` | `true` (`values.yaml:318`) | A | |
| `providers.kubernetesIngress.publishedService.enabled` | `true` | `true` (`values.yaml:330`) | A | El bloque `kubernetesIngress` entero sobra. |
| `service.type` | `LoadBalancer` | `LoadBalancer` (`values.yaml:1013`) | A | `ipFamilyPolicy` y `spec.externalTrafficPolicy` sí son no-default (D). |
| `ingressClass.enabled` | `true` | `true` (`values.yaml:119`) | A | |
| `ingressClass.isDefaultClass` | `true` | `true` (`values.yaml:120`) | A | El bloque `ingressClass` entero sobra. |
| `tolerations` (`CriticalAddonsOnly`, `control-plane:NoSchedule`) | 2 tolerations | `[]` (`values.yaml:1146`) | C | Sin efecto hoy: el nodo `nas` no tiene taints (`kubectl get nodes` → `<none>`). Es copia del HelmChart que trae k3s. Riesgo de quitarlas: ninguno salvo que en el futuro se taintee el nodo. Dudoso: se puede mantener como red de seguridad. |
| `--entryPoints.web.transport.respondingTimeouts.readTimeout=3600s` | 3600s | 60s (comentario del propio fichero; sin fuente upstream verificada) | C (probable) | El entrypoint `web` redirige todo a `websecure` (`ports.web.http.redirections`) y ninguna IngressRoute usa `web` (`lib/utils/ingressRoute.libsonnet:42,68` solo `websecure`); no hay uploads largos por `web`. |
| `--entryPoints.web.forwardedHeaders.trustedIPs=<CF>` | CIDRs Cloudflare | `[]` (`values.yaml:867-868`) | D (dudoso) | En `web` solo se sirven redirecciones; podría ser irrelevante, pero afecta a si se respeta `X-Forwarded-Proto` de Cloudflare en la redirección. No lo quitaría sin probar. |
| `--certificatesresolvers.letsencrypt.acme.dnschallenge=true` | `true` | sin fuente | D (dudoso) | Posiblemente implícito al fijar `dnschallenge.provider`, pero el ejemplo oficial (`docs/content/user-guides/docker-compose/acme-dns/docker-compose.yml@v3.6.10:13-14`) pone ambos → no lo marco A. |
| `ports.web.http.redirections.entryPoint.scheme` | `https` | — | D | Obligatorio: el template falla si se redirige a un puerto TLS sin `scheme: https` (`templates/_podtemplate.tpl:660`). |

Nota (no es redundancia): `additionalArguments` de ACME, trustedIPs y readTimeout tienen equivalentes tipados en el chart (`certificatesResolvers` `values.yaml:1092`, `ports.<ep>.forwardedHeaders.trustedIPs`, `ports.<ep>.transport.respondingTimeouts.readTimeout`). Mover a esos campos no elimina líneas; solo estilo.

#### PRs sugeridas
- [A] Eliminar de `lib/system/traefik/traefik.libsonnet` los 14 valores A (bloques `metrics`, `ports.metrics`, `ports.websecure`, `ingressClass`, `providers.kubernetesIngress`, `persistence.enabled`, `logs.general`, `service.type`, `kubernetesCRD.enabled/allowEmptyServices`). Render idéntico.
- [C] Quitar `--entryPoints.web...readTimeout` (y opcionalmente `tolerations`) en `lib/system/traefik/traefik.libsonnet`.
- [B] Montar hostPath `/data/traefik` en otra ruta y apuntar `acme.storage` allí para borrar el bloque `persistence` (`lib/system/traefik/traefik.libsonnet`). Riesgo: re-emisión del cert si la ruta falla.

### crowdsec (chart `crowdsec@0.23.0`, app `v1.7.7`)

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `tls.enabled` | `false` | `false` (`charts/crowdsec/values.yaml:167`) | A | Render idéntico sin ella. |
| `lapi.replicas` | `1` | `1` (`values.yaml:254`) | A | |
| `lapi.metrics.enabled` | `true` | `true` (`values.yaml:395`) | A | |
| `lapi.metrics.serviceMonitor.enabled` | `false` | `false` (`values.yaml:402`) | A | |
| `lapi.metrics.podMonitor.enabled` | `false` | `false` (`values.yaml:411`) | A | El bloque `lapi.metrics` entero sobra (el comentario "follow-up" también). |
| `agent.persistentVolume.config.enabled` | `false` | `false` (`values.yaml:558`) | A | |
| `agent.persistentVolume.data.enabled` | `false` | no existe: el agente solo tiene `persistentVolume.config` (`values.yaml:554-569`); ningún template lee `agent.persistentVolume.data` (solo `lapi.persistentVolume.data`) | C | Con lo anterior, `agent.persistentVolume` entero sobra. |
| `agent.env MAXMIND_ACCOUNT_ID` / `MAXMIND_LICENCE_KEY` (+ SealedSecret `crowdsec-maxmind-sealed-secret`) | secretKeyRef | Ni el entrypoint de la imagen (`build/docker/docker_start.sh@v1.7.7`, sin referencias a MAXMIND/licen) ni el chart (`templates/`) ni el código Go leen esas variables; las mmdb de `geoip-enrich` las descarga el hub de CrowdSec | C | Muertas. Se puede borrar el env, el SealedSecret `maxmindSealedSecret` y las claves de `crowdsec.secrets.json`. Riesgo: nulo funcional; borra un Secret (prune de ArgoCD). |
| `agent.env COLLECTIONS` → `crowdsecurity/linux` | incluida | Preinstalada en la imagen (`build/docker/Dockerfile@v1.7.7:27`; README `:85` "by default crowdsecurity/linux is installed") | A (app) | Reinstalar es no-op. Cambia el render (string del env) pero no el comportamiento. |
| `agent.env COLLECTIONS` → `crowdsecurity/base-http-scenarios` | incluida | Ya es subcolección de `crowdsecurity/traefik` (hub `collections/crowdsecurity/traefik.yaml`, rama master — el hub no está versionado) | A (app) | |
| `agent.env PARSERS=crowdsecurity/geoip-enrich` | `crowdsecurity/geoip-enrich` | Incluido en `crowdsecurity/linux` (hub `collections/crowdsecurity/linux.yaml`) | A (app) | Toda la variable `PARSERS` sobra. |
| `config.config.yaml.local` → bloque `api.server.auto_registration` | copia del default | El default del chart es exactamente ese bloque (`values.yaml:120-131`, mismos 4 rangos, otro orden) | D | No se puede quitar: `config.yaml.local` es un string que sustituye al default; si lo quitamos se pierde el auto-registro. Es una copia obligada. |
| `db_config.sslmode` | `disable` | Si vacío no se añade al DSN (`pkg/csconfig/database.go@v1.7.7:206`) → default de pgx v4 = `prefer` (`jackc/pgconn config.go@v1.14.3:201`) | D (dudoso) | "Casi igual": `prefer` intenta TLS y cae a texto plano. No es A. |
| `db_config.port` | `5432` | sin default: se formatea `port=%d` tal cual (0 si falta) (`database.go@v1.7.7:203`) | D | Obligatorio. |
| `lapi.persistentVolume.{data,config}.enabled` | `false` | `true` (`values.yaml:334,348`) | D | Necesario (datos en Postgres, credenciales en Secret). |
| `lapi.storeCAPICredentialsInSecret` / `storeLAPICscliCredentialsInSecret` | `true` | `false` (`values.yaml:441,445`) | D | Necesarios sin PV de config. |

#### PRs sugeridas
- [A] Quitar `tls`, `lapi.replicas`, `lapi.metrics`, `agent.persistentVolume.config` de `lib/system/crowdsec/crowdsec.libsonnet` (render idéntico).
- [C] Quitar `agent.persistentVolume.data`, env `MAXMIND_*`, `maxmindSealedSecret` y sus claves en `lib/system/crowdsec/crowdsec.libsonnet` + `crowdsec.secrets.json`.
- [A] Reducir `COLLECTIONS` a `crowdsecurity/traefik crowdsecurity/http-cve` y borrar `PARSERS` (`lib/system/crowdsec/crowdsec.libsonnet`). Riesgo bajo; verificar con `cscli hub list` tras el rollout.

### sealed-secrets (chart `sealed-secrets@2.18.4`, app `0.36.1`)

No se pasan `values` (solo `namespace: kube-system`). Nada que limpiar en el libsonnet. Relacionado (script que depende del nombre del controller):

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `kubeseal --controller-namespace kube-system` (`scripts/encrypt-secret.sh:28,38`) | `kube-system` | `metav1.NamespaceSystem` (`cmd/kubeseal/main.go@v0.36.1:85`) | A | Flag redundante. |
| `kubeseal --controller-name sealed-secrets` (`scripts/encrypt-secret.sh:27,37`) | `sealed-secrets` | `sealed-secrets-controller` (`main.go@v0.36.1:86`); el chart nombra con el release → `sealed-secrets` (`templates/_helpers.tpl` fullname) | B | Con `fullnameOverride: sealed-secrets-controller` (`values.yaml:11`) el flag sobra — pero cambia 1 línea por 1 línea. Riesgo: renombra Deployment/Service/RBAC del controller (ArgoCD prunea los viejos); las claves de sellado se descubren por label, no se pierden, pero hay ventana sin controller. Poco valor. |
| `kubeseal --scope strict` | `strict` | Help: "Mandatory for --raw" (`main.go@v0.36.1:99`) | D | Obligatorio con `--raw`. |

#### PRs sugeridas
- [A] Quitar `--controller-namespace kube-system` de `scripts/encrypt-secret.sh`.
- [B] (bajo valor) `fullnameOverride: sealed-secrets-controller` en `lib/system/sealed-secrets/sealed-secrets.libsonnet` + quitar `--controller-name` del script.

### reloader (chart `reloader@2.2.9`, app `v1.4.14`)

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `reloader.watchGlobally` | `true` | `true` (`charts/reloader/values.yaml:47`) | A | Render idéntico. El bloque `values` entero sobra. |
| (ausente) `reloader.autoReloadAll` | `false` | `false` (`values.yaml:27`) | B | Si se pusiera `true`, sobraría el estampado de `reloader.stakater.com/auto` en `lib/utils/core.libsonnet:26-29`. Riesgo: afectaría también a workloads fuera de nuestro git (componentes de k3s en `kube-system`: coredns, local-path, metrics-server) y a los charts Helm; hoy el estampado ya cubre todo lo nuestro. No recomendado. |

#### PRs sugeridas
- [A] Quitar `values.reloader.watchGlobally` de `lib/system/reloader/reloader.libsonnet`.

### argocd (chart `argo-cd@9.4.10`, app `v3.3.3`)

| Opción | Valor actual | Default (fuente) | Cat. | Riesgo / nota |
|---|---|---|---|---|
| `externalRedis.port` | `6379` | `6379` (`charts/argo-cd/values.yaml:1858`) | A | Render idéntico. |
| `configs.rbac.scopes` | `'[groups]'` | `"[groups]"` (`values.yaml:476`) | A | |
| `redisSecretInit.enabled` | `false` | `true` (`values.yaml:1867`), pero todos los templates exigen `not .Values.externalRedis.host` (`templates/redis-secret-init/job.yaml:1` y role/rolebinding/serviceaccount) | C | Sin efecto al tener `externalRedis.host`. Render idéntico sin ella (verificado). |
| `configs.cm.url` | `https://argocd.danielramos.me` | preset `url = https://<global.domain>` (`templates/_helpers.tpl:203`), `global.domain: argocd.example.com` (`values.yaml:45`) | B | Con `global.domain: argocd.danielramos.me` sobra `configs.cm.url`. **Además corrige un bug latente**: hoy `argocd-notifications-cm` renderiza `argocdUrl: https://argocd.example.com` (`templates/argocd-configs/argocd-notifications-cm.yaml:11`). Verificado por render: el único otro cambio es ese. Riesgo: bajo; reinicio de pods por cambio de ConfigMap. El host de la IngressRoute podría derivarse del mismo valor. |
| `redis.enabled` | `false` | `true` (`values.yaml:1437`) | D | Necesario: sin él el chart despliega el Redis embebido (verificado por render). |
| `dex.enabled` | `false` | `true` (`values.yaml:1123`) | D | |
| `configs.params.server.insecure` / `redis.db` | `true` / `1` | no presentes en params por defecto | D | TLS lo termina Traefik; DB 1 para no chocar en valkey compartido. |
| `configs.cm.admin.enabled` | `'false'` | `true` (`values.yaml:212`) | D | |
| `configs.secret.createSecret` | `false` | `true` (`values.yaml:684`) | D | |

#### PRs sugeridas
- [A] Quitar `externalRedis.port` y `configs.rbac.scopes` de `lib/system/argocd/argocd.libsonnet`.
- [C] Quitar `redisSecretInit` de `lib/system/argocd/argocd.libsonnet`.
- [B] Sustituir `configs.cm.url` por `global.domain: 'argocd.danielramos.me'` en `lib/system/argocd/argocd.libsonnet` (arregla `argocdUrl` de notificaciones). Riesgo: self-management de ArgoCD (la app `argocd` se sincroniza a sí misma); cambio solo de ConfigMaps.

#### PRs sugeridas (resumen global)
- [A] traefik: borrar 14 valores por defecto — `lib/system/traefik/traefik.libsonnet`
- [A] crowdsec: borrar `tls`, `lapi.replicas`, `lapi.metrics`, `agent.persistentVolume.config` — `lib/system/crowdsec/crowdsec.libsonnet`
- [A] crowdsec: simplificar `COLLECTIONS` y borrar `PARSERS` — `lib/system/crowdsec/crowdsec.libsonnet`
- [A] reloader: borrar `watchGlobally` — `lib/system/reloader/reloader.libsonnet`
- [A] argocd: borrar `externalRedis.port`, `configs.rbac.scopes` — `lib/system/argocd/argocd.libsonnet`
- [A] sealed-secrets: borrar `--controller-namespace` — `scripts/encrypt-secret.sh`
- [C] crowdsec: borrar env `MAXMIND_*` + `crowdsec-maxmind-sealed-secret` + `agent.persistentVolume.data` — `lib/system/crowdsec/crowdsec.libsonnet`, `lib/system/crowdsec/crowdsec.secrets.json`
- [C] argocd: borrar `redisSecretInit` — `lib/system/argocd/argocd.libsonnet`
- [C] traefik: borrar readTimeout del entrypoint `web` (y opcional `tolerations`) — `lib/system/traefik/traefik.libsonnet`
- [B] argocd: `global.domain` en lugar de `configs.cm.url` — `lib/system/argocd/argocd.libsonnet`
- [B] traefik: mover hostPath ACME fuera de `/data` para eliminar `persistence` — `lib/system/traefik/traefik.libsonnet`
- [B] (bajo valor) sealed-secrets: `fullnameOverride` + quitar `--controller-name` — `lib/system/sealed-secrets/sealed-secrets.libsonnet`, `scripts/encrypt-secret.sh`

## Estado de aplicación

- F01 (`230d226`): aplicados los 14 A de traefik, `tls`/`lapi.replicas`/`lapi.metrics`/`agent.persistentVolume.config` de crowdsec, `watchGlobally` de reloader (bloque `values` eliminado), `externalRedis.port`/`configs.rbac.scopes` de argocd y `--controller-namespace` de `encrypt-secret.sh`; render idéntico. Descartado: nada.
- F02 (`5bf50f4`): aplicado el ClusterRole de kube-state-metrics alineado con `examples/standard/cluster-role.yaml@v2.20.0` (`endpointslices`, mutating/validating admission policies + bindings, `ingressclasses`); los `forbidden` pasan de 156 líneas/10 min a 0 y aparecen las series `kube_endpointslice_*`. Descartado: nada. Residual: k3s v1.34 no sirve `admissionregistration.k8s.io/v1` `MutatingAdmissionPolicy(Binding)` (GA en 1.36), así que KSM sigue logueando `Failed to watch … could not find the requested resource` para esos dos tipos (~6 líneas/min); se va solo al subir el clúster a 1.36 (la alternativa, fijar `--resources` con 30 tipos, contradice la auditoría).
- F03 (`2143142`): aplicado `global.domain: argocd.danielramos.me` en argocd y quitado `configs.cm.url` (B); el único cambio de render es `argocdUrl` de `argocd-notifications-cm` (`argocd.example.com` → `argocd.danielramos.me`), con lo que se corrige el problema real 4. `argocd-cm` mantiene la misma `url` y el login SSO redirige a Authelia. Descartado: derivar el host de la IngressRoute de `global.domain` (ganancia nula).
- F03b (`b0bdaa1`): desactivadas las notificaciones de Argo CD (`notifications.enabled: false`, decisión del usuario: no se usaban); ArgoCD podó el Deployment, ConfigMap, Secret, SA y RBAC del controlador. Descartado: nada.
- F04 (`eb518a8`, `f25bcb5`, `862e70a`): quitados `oidc.debug` de sftpgo, `log.level: debug` de authelia y `debug` de slskd (ninguno era intencionado). Descartado: nada.
- F05 (`b0bdaa1`, `1bf2469`): aplicadas todas las A del informe salvo las de abajo (crowdsec `COLLECTIONS`/`PARSERS` verificado con `cscli`). Descartado: wger `NUMBER_OF_PROXIES` (→ F07); laliga-proxy `LALIGA_PROXY_UPSTREAM` (se deja explícito); squaremap `listen 80;` (error del informe: con `listen [::]:80;` presente, quitarlo deja nginx solo en IPv6); postgres `ENCODING 'UTF8'` (A condicional sin verificar); lo marcado ⚠.
- F06 (`b0bdaa1`, `1bf2469`): aplicadas las C de crowdsec (`MAXMIND_*` + SealedSecret podado, `agent.persistentVolume.data`), argocd `redisSecretInit`, traefik `readTimeout` de `web`, grafana `maxLines` del DS VictoriaMetrics, loki `fsGroup` y comentarios (el hostPath es `root:root` 777, no uid 10001), navidrome `ND_SPOTIFY_*`, synapse `data_directory`/`form_secret_path`/`msc3202_device_masquerading` + emptyDir `/data`, couchdb `require_valid_user`/`[httpd] enable_cors` (401 y CORS idénticos), wger `WGER_INSTANCE`, minecraft-backup `RESTIC_HOST`, `$schema` de beets/sftpgo, beets `convert.ffmpeg`, comentario de tor-proxy y jellyfin `supplementalGroups`/`fsGroup` (`/dev/dri/renderD128` RW y VA-API OK). Descartado: registration de mautrix (→ F09), `retention_period` de Loki (→ F12), clave `SIGNING_KEY` de wger (→ F07), `tolerations` de traefik (dudosa).
- F10 (`b0bdaa1`): tor-proxy fijado al `0.4.9.8` que corría (Renovate lo subió a `0.4.9.18` en #419, `6973704`); plugin de Grafana fijado con `GF_PLUGINS_PREINSTALL_SYNC: victoriametrics-metrics-datasource@1.0.3` (sustituye a `GF_INSTALL_PLUGINS`; Renovate no vigila esta versión). norznab sale por Tor y el DS de VictoriaMetrics responde. Descartado: nada.
- F07 (`25b4cfa`): wger con un par JWT RS256 nuevo (`JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY` en formato JWK base64 de `generate-jwt-keys`, sellados en strict) y sin `SIGNING_KEY`. Desaparece el aviso `JWT … are not set`. `NUMBER_OF_PROXIES` 1 → 3, no 2 como decía el informe: `gym` pasa también por Cloudflare, así que `X-Forwarded-For` llega como cliente, Cloudflare y Traefik. Verificado con el nuevo campo `forwarded_for` del log de nginx. Descartado: nada.
- F08 (`2077c0e`): grimmory con `DATABASE_HOST` + `DATABASE_NAME`, de modo que vuelven los parámetros `connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true` (y `createDatabaseIfNotExist`) de upstream. Los timestamps son idénticos antes y después (en invierno Canarias = UTC). Descartado: nada.
- F11 (sin commit): **descartada**. Navidrome no permite borrar la biblioteca 1 por diseño (v0.64.2 `persistence/library_repository.go`: `Delete` → `library with ID 1 cannot be deleted`), y `StoreMusicFolder()` la reapunta a `ND_MUSICFOLDER` (`/music`) en cada arranque. Se queda vacía. Ojo: es la única con "Default for New Users", así que un usuario nuevo no vería música hasta asignarle `Dani`/`Cris`.
- F12 (`5df3693`): Loki con retención de 30 días (`compactor.retention_enabled`, `delete_request_store: filesystem`, `retention_period: 720h`). El compactor ya genera marcadores; el borrado físico llega tras el `retention_delete_delay` de 2 h (23G en `/data/loki/data` al desplegar). Descartado: nada.
- F09 (`88f7318`): `synapse.registration.yaml` pasa a ser la fuente única del registration. Synapse lo renderiza con un init container `envsubst` (los tokens salen de `matrix-whatsapp-appservice-sealed-secret`), y se podan `matrix-registration-sealed-secret` y el ConfigMap `registration-yaml`. Antes se comprobó por hash que los tokens de las dos copias coincidían. mautrix-whatsapp corre con `runAsUser/runAsGroup/fsGroup: 1337` y sin `-r`, sin montaje y sin `envsubst` del registration. No hace falta `chown`: no tiene hostPath. Ping HS↔AS 200 y WhatsApp CONNECTED. Descartado: volver al entrypoint de la imagen, porque `docker-run.sh` exige `/data/registration.yaml` y reescribe el config con `yq`; se mantiene `command` con `-n`.
- F13 (`e9d1c3f`, `de46e2a`, `2651011`, `307109e`, `4abc6d3`): aplicados immich sin bloque `machineLearning` (usa `http://immich-machine-learning:3003`, ML healthy), minecraft-backup con `args: ['now']` sin `BACKUP_INTERVAL`/`INITIAL_DELAY` (Job manual: snapshot restic como host `minecraft` + prune OK), grafana con datasources en `/etc/grafana/provisioning/datasources` sin `GF_PATHS_PROVISIONING` (UIDs intactos), mc-router con el uid 65532 de la imagen (ping de estado OK) y beets con `/data/beets/data` en `/config`, `musiclibrary.blb` → `library.db` en el host, sin `library`/`statefile` e `import.log: /config/beet.log` (`beet stats` idéntico: 4173 tracks, 343 álbumes). Descartado: node-exporter solo con `/`→`/host` (`02cb16d`, revertido en `84f3b08`), porque el sysfs del contenedor enmascara `thermal_throttle` y se perdían las 9 series `node_cpu_{core,package}_throttles_total`. Alternativa posible: `--path.sysfs=/host/sys` sin volumen propio.
- F14 (`e0c898b`, `2a2a2d1`): Promtail sustituido por Grafana Alloy v1.22.0 (DaemonSet `alloy`, posiciones en `/data/alloy`), con las mismas etiquetas y stages y traspaso de posiciones desde el `positions.yaml` de Promtail. De paso se corrige el glob de pods, que duplicaba los logs de los pods multicontenedor con el `container` equivocado. Descartado: la B de `/host/var/log` (se mantiene para que el traspaso por ruta y la etiqueta `filename` sean idénticos); la B de la clave del ConfigMap ya no aplica. Residual: el cursor del journal no se reutilizó (en v1.22.0 la conversión guarda `labels: '{}'` y el lector busca `""`), así que la hora 16:00–17:00 UTC del 2026-12-08 del journal está ingerida dos veces. No se ve en las consultas de logs, pero cuenta doble en métricas.
- Fuera de fases — grimmory (`c6d4141`): pasa de root (`USER_ID/GROUP_ID: 0`) al uid/gid 1000 por defecto de la imagen tras `chown -R 1000:1000 /cold-data/grimmory` en el host (adelanta el B marcado ⚠). `.snapshots` de snapper devuelto a `root:root`.
- Fuera de fases — sftpgo (`97cd7dd`): el B "quitar `runAsUser: 0`" era incorrecto (root necesario para el `chown` por usuario). Aplicado en su lugar: `drop [ALL]` + `add [CHOWN, DAC_OVERRIDE, FOWNER]`, `allowPrivilegeEscalation: false`, seccomp `RuntimeDefault`. Verificado: `CapEff 0xb`, crear/chown/chmod/utimes en la carpeta de otro usuario OK, `mknod` denegado.
- Cierre: F09 verificada (mensajes procesados por el bridge a las 16:47 UTC); F14 cerrada aceptando la hora de journal duplicada. Tarea padre en Done.
