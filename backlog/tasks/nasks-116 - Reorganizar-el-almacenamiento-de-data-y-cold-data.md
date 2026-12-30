---
id: NASKS-116
title: Reorganizar el almacenamiento de data y cold-data
status: Done
assignee: []
created_date: '2026-12-06T12:00:00Z'
updated_date: '2026-12-30T09:19:19Z'
field_updated_at:
  content: '2026-12-30T09:19:19.109Z'
  status: '2026-12-30T09:19:19.109Z'
labels:
  - kotlin-migration-review
  - storage
  - media
  - security
dependencies: []
priority: low
workflow_history:
  - at: '2026-12-30T09:19:19Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3, 4, 5, 6]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Llevar todas las rutas de datos de las apps a la convención del DSL de cdk8s (`/data/<app>/…`, `/cold-data/<app>/…` y la biblioteca compartida `/cold-data/media/…`) y aislar la biblioteca multimedia por tipo de contenido, para que cada *arr solo pueda modificar lo suyo.

## 🎯 Contexto funcional

El DSL de cdk8s deriva las rutas hostPath por convención (`AppData`, `ColdData`, `MediaLibrary`). 27 de las 47 rutas de datos de producción ya la siguen. Las demás se mantienen con `HostPath(...)` explícito y un `// TODO` que apunta a esta tarea.

Además, Deluge, Radarr, Sonarr y Lidarr montan `/cold-data/media` entera con permiso de escritura y el mismo `PUID`. Cualquier *arr puede modificar contenido que no es suyo (por ejemplo, Sonarr borrando películas).

Esto se dejó fuera de la migración a cdk8s a propósito: no es un renombrado inofensivo, sino **mover datos en el disco del NAS**.

## ⚙️ Contexto técnico

**Rutas fuera de la convención** (`/data/<app>` o `/cold-data/<app>`):

| App | Hoy | Con la convención |
|---|---|---|
| deluge, lidarr, prowlarr, radarr, slskd, sonarr | `/data/arr/<app>` | `/data/<app>` |
| postgres | `/cold-data/postgres-backups` | `/cold-data/postgres/backups` |
| jdownloader | `/cold-data/downloads` | ¿`/cold-data/jdownloader/downloads` o almacenamiento compartido? |
| facturascripts | `/cold-data/contabilidad` | ¿`/cold-data/facturascripts/contabilidad` o almacenamiento compartido? |
| matrix | `/cold-data/synapse/media` | `/cold-data/matrix/synapse/media` (decidir al portar Matrix) |

`contabilidad` y `downloads` probablemente se usan desde fuera del clúster (Samba corre en el host), y su nombre actual describe bien lo que son. Valorar si tratarlos como almacenamiento compartido, igual que la biblioteca, en lugar de asignarlos a una app.

**Aislar la biblioteca:** hoy los hardlinks funcionan porque Deluge y los *arr montan la misma raíz (`/cold-data/media`) en la misma ruta (`/data`). Un hardlink solo funciona dentro de un mismo montaje. La alternativa es organizar por tipo de contenido, con descargas y biblioteca dentro de cada tipo:

```
/cold-data/media/
├── movies/{downloads,library}   ← Radarr monta solo /movies
├── tv/{downloads,library}       ← Sonarr monta solo /tv
└── music/{downloads,library}    ← Lidarr monta solo /music
```

Deluge seguiría viéndolo todo (descarga de todo), salvo que se separe por categorías. slskd monta hoy `library/all`, `downloads` e `incomplete` por separado, así que entre ellos no hay hardlinks (mover es copiar y borrar).

**Puntos delicados:**
- **snapper/btrfs:** `/cold-data` tiene snapshots de snapper. Hay que revisar subvolúmenes, configuración y retención antes de mover nada, para no romper los snapshots ni duplicar espacio.
- Los `mv` dentro de un mismo disco son instantáneos, pero hay que parar cada app mientras se mueve.
- Las rutas también viven fuera del repo: carpetas raíz y rutas del cliente de descarga en las bases de datos de cada *arr, comparticiones de Samba en el host y scripts de copia del host.
- Jellyfin, Navidrome, beets y slskd leen la biblioteca y hay que revisarlos.

Código afectado (rama cdk8s): las apps con `HostPath(...)` explícito marcadas con `// TODO NASKS-116 (Reorganizar el almacenamiento de data y cold-data)`, y los helpers `AppData`/`ColdData`/`MediaLibrary` de `dsl/pod/Mounts.kt`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Plan de la nueva estructura validado contra la configuración de snapper/btrfs (subvolúmenes, snapshots y retención) antes de mover nada
- [x] #2 Rutas de las apps en la convención: config de los *arr en `/data/<app>`, backups de Postgres en `/cold-data/postgres/backups`, y decisión tomada (y aplicada) para `contabilidad`, `downloads` y `synapse/media`
- [x] #3 Radarr, Sonarr y Lidarr montan solo su tipo de contenido y los hardlinks siguen funcionando (comprobado con una descarga real por tipo)
- [x] #4 Carpetas raíz y rutas del cliente de descarga de cada *arr apuntando a la nueva estructura
- [x] #5 Jellyfin, Navidrome, beets, slskd y Samba funcionando con la nueva estructura, y los snapshots de snapper cubriendo todo el contenido
- [x] #6 Sin `HostPath(...)` explícito para datos de apps en el código de cdk8s (solo rutas del sistema), y sin `// TODO` de esta tarea
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Decidido con el usuario el 19-12-2026, con acceso físico al NAS. Prioridad: simplificar el código.

### Fase 1: config de los *arr y biblioteca por tipo (esta tarea)

**Estructura final** (todo dentro del subvolumen `/cold-data/media`, así que los `mv` son instantáneos y los hardlinks se conservan):

```
/data/{deluge,lidarr,prowlarr,radarr,slskd,sonarr}/   ← mv desde /data/arr/<app>
/cold-data/media/
├── movies/{torrents,library}    ← Radarr monta movies/ en /data/movies
├── tv/{torrents,library}        ← Sonarr monta tv/ en /data/tv
├── music/{downloads,incomplete,library}   ← sin cambios; Lidarr monta music/ en /data/music
├── torrents/                    ← solo descargas manuales de Deluge (sin label)
└── videos/
```

**Decisiones**
- Deluge **no** ve la biblioteca: monta solo `torrents/`, `movies/torrents` y `tv/torrents`. Se descarta tener un Deluge por tipo.
- Las rutas dentro de los contenedores son idénticas en Deluge y en cada *arr (`/data/<tipo>/torrents`), así que no hace falta remote path mapping.
- Se descarta mantener las rutas antiguas dentro de los contenedores: se reconfiguran las apps.
- Lidarr no tiene ningún cliente de descarga configurado (solo usa slskd), así que no necesita `music/torrents`.
- Los torrents antiguos de `torrents/` se quedan donde están y siguen compartiéndose. Los ya importados conservan su hardlink. Solo las descargas nuevas van a `<tipo>/torrents`.
- Samba, los timers y fstab del host no apuntan a nada de esto (comprobado el 19-12). Solo `~/fix-audio-castellano.sh`, un script de un solo uso, usa `media/tv/…`.
- Se borran los restos: `/data/arr/mediamanager`, `/data/arr/prowlarr.bak-20261214-2307` y `/data/transmission`.

**Código**
1. `Servarr`: `library: Boolean` pasa a `library: String?` (`"movies"`, `"tv"`, `"music"`, o `null` en Prowlarr). Monta `MediaLibrary(library) at "/data/$library"`, y la config pasa a `AppData(at = "/config")`.
2. `Deluge`: `AppData(at = "/config")`, `MediaLibrary("torrents") at "/data/torrents"`, y `MediaLibrary("<tipo>/torrents") at "/data/<tipo>/torrents"` para movies y tv.
3. `Slskd`: `AppData(at = "/app")`.
4. Quitar los `TODO` de esta tarea en esos ficheros. `scripts/golden-master.sh` debe mostrar diff solo en deluge, radarr, sonarr, lidarr, prowlarr y slskd.

**Configuración de las apps** (capacidades comprobadas el 19-12: SQLite legible con `nix shell nixpkgs#sqlite`, y API de los *arr accesible desde el host leyendo la `ApiKey` de `config.xml` sin mostrarla. Para escribir, mejor la API que el SQLite)
- Radarr 7.0 y Sonarr 4.0: el cliente Deluge admite `downloadDirectory` por cliente. Se fija a `/data/movies/torrents` y `/data/tv/torrents`.
- Radarr: la carpeta raíz pasa de `/data/movies/` a `/data/movies/library/`, con el editor masivo sin mover ficheros (`PUT /api/v3/movie/editor`, `moveFiles=false`).
- Sonarr: la carpeta raíz pasa de `/data/tv/` a `/data/tv/library/`, por el mismo procedimiento (`series/editor`).
- Lidarr: la carpeta raíz `/data/music/library/all/` no cambia.
- Jellyfin: las bibliotecas Películas y Series pasan de `/media/movies` y `/media/tv` a `/media/movies/library` y `/media/tv/library`. Videoclips (`/media/videos`) no cambia.
- Deluge: `download_location` sigue en `/data/torrents`, para las descargas manuales.

**Orden de ejecución**
1. Snapshot manual de snapper en `media` y backup de `/data/arr`.
2. Pausar el auto-sync de ArgoCD y escalar a 0 deluge y los *arr.
3. En el host, mover la config (`/data/arr/<app>` → `/data/<app>`) y la biblioteca (`movies/*` → `movies/library/`, `tv/*` → `tv/library/`). Crear `movies/torrents` y `tv/torrents` con el owner de media.
4. Merge de la PR y reactivar el auto-sync.
5. Reconfigurar las carpetas raíz, `downloadDirectory` y las bibliotecas de Jellyfin. Lanzar un escaneo.
6. Verificar: una descarga real por tipo se importa como hardlink (mismo inode), y Jellyfin no pierde elementos.
7. Borrar los restos (mediamanager, prowlarr.bak, transmission).

### Fase 2 (aparte): subvolúmenes propios
`postgres-backups` → `postgres/backups`, `downloads` (jdownloader + Samba), `contabilidad` (snapper) y `synapse/media` → `matrix/`. Son subvolúmenes btrfs, no carpetas: hay que renombrarlos o recrearlos, y `downloads` está compartido por Samba.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
**Fase 1 ejecutada el 19-12-2026** (PR #520 y #523), con k3s parado (`systemctl stop k3s` + `k3s-killall.sh`, porque el unit tiene `KillMode=process`).

- Config de los *arr, Deluge y slskd en `/data/<app>`. Biblioteca en `movies/{library,torrents}` y `tv/{library,torrents}`. Hardlink probado: Deluge escribe en `/data/movies/torrents`, Radarr enlaza en `library/` y el inode es el mismo.
- Radarr y Sonarr: carpeta raíz, rutas de películas y series, colecciones y `downloadDirectory` del cliente Deluge cambiados en SQLite con las apps paradas. Seerr: `activeDirectory` cambiado en `settings.json`.
- **Jellyfin: no cambiar sus rutas.** Al cambiar sus bibliotecas a `…/library`, el escaneo trató la carpeta antigua `/media/movies` (que seguía en su BD) como contenido mixto, convirtió `library/` en la serie «Silent Library» y dio de baja las películas. Solución (#523): montar `movies/library` en `/media/movies` y `tv/library` en `/media/tv`, y restaurar `jellyfin.db` del snapshot btrfs `@pre-2605-20261219` (17:05 UTC). Se perdió la actividad de Jellyfin de 17:05 a 19:50. Tras un escaneo completo hay 361 películas, 34 series y 1515 episodios, igual que antes.
- `jellyfin.db` ya tenía índices inconsistentes (`sqlite_autoindex_Users_1`, `IX_ActivityLogs_DateCreated`) antes de este cambio. Viene seguramente del arreglo del GUID en mayúsculas; hay que hacer un `REINDEX` aparte.
- Borrados `/data/arr` (con mediamanager y prowlarr.bak) y `/data/transmission`.
- Copias que quedan, para borrar cuando se confirme que todo va bien: `/data/arr.bak-20261219-reorg`, `/data/jellyfin/broken-20261219-reorg`, `/data/jellyfin/config/root/default.bak-20261219-reorg`, `/data/seerr/settings.json.bak-20261219-reorg` y el snapshot 7779 de snapper en `media`.
- **Descargas en curso rotas tras el corte** (Radarr y Sonarr ya no veían `/data/torrents`). Arreglado con Deluge parado: los 228 torrents con label `radarr`/`sonarr` se movieron con `mv` a `<tipo>/torrents` (198 con ficheros; 19 al 0 %), y se reescribió `save_path` en `torrents.state` (pickle) y `torrents.fastresume` (bencode). Al arrancar, Deluge no recomprobó nada y no hubo errores. Copia del estado anterior en `/data/deluge/state.bak-20261219-paths`. Radarr ve sus 36 descargas en `/data/movies/torrents` y Sonarr sus 99 en `/data/tv/torrents`. En `media/torrents` quedan solo los 2 torrents manuales y 27 entradas sin torrent de los *arr.
- «Move Storage» de Deluge entre montajes deja el progreso a 0 % y obliga a recomprobar (~45 MB/s): para mover en bloque es mejor parar Deluge y editar el estado.
- Prueba de punta a punta: una captura nueva de Radarr se guarda directamente en `/data/movies/torrents`, y un hardlink de `torrents/` a `library/` dentro de Radarr conserva el inode. Falta ver una importación real terminada: la captura de prueba (Los Simpson) no tiene seeders. La fase 2 (subvolúmenes `postgres-backups`, `downloads`, `contabilidad` y `synapse`) queda abierta.

**Fase 2 ejecutada el 20-12-2026** (PR #535), sin parar k3s: solo se pararon synapse y jdownloader, con el auto-sync de ArgoCD desactivado en `argocd`, `matrix` y `jdownloader` (hay que quitarlo también en `argocd`, porque es la que gestiona las demás Applications y si no deshace el cambio).

- Subvolúmenes renombrados con `mv` (atómico, los `.snapshots` van con ellos): `synapse` → `matrix`, `contabilidad` → `facturascripts/contabilidad`, `postgres-backups` → `postgres/backups`. `downloads` se queda en su sitio (Samba) y jdownloader escribe ahora en `downloads/jdownloader` con el helper `SharedFolder`.
- snapper (`system`, commit `752ff27`): las configs pasan a llamarse `matrix` y `facturascripts`, y conservan el historial.
- Verificado: synapse arranca y ve su media antigua, un `postgres-logical-dump` lanzado a mano escribe 12 dumps en `/cold-data/postgres/backups/logical`, `facturascripts-myfiles-backup` termina bien y jdownloader arranca.

**Revisión final del 30-12-2026**

- **Importaciones reales con hardlink:** desde el 20-12 hay 80 vídeos de películas y 237 de series en `library/` que comparten inode con su descarga en `<tipo>/torrents`. Las últimas son del 30-12 (Radarr) y del 29-12 (Sonarr).
- **Música:** no aplica el hardlink. Lidarr no tiene cliente de descarga ni ha importado nada desde el 20-12; la música entra por slskd y beets, y hay álbumes nuevos en la biblioteca del 29-12. Lidarr ve su carpeta raíz.
- **Montajes:** Radarr, Sonarr y Lidarr montan solo su parte de la biblioteca, y las carpetas raíz son accesibles.
- **Apps:** Jellyfin y Navidrome cargan su contenido (comprobado en el navegador); beets está en marcha y Samba, activo.
- **snapper:** cubre `media`, `matrix` y `facturascripts/contabilidad`.
- **`postgres/backups`** ha dejado de ser un subvolumen: ahora es un directorio normal, en la misma ruta. No tenía snapshots.
<!-- SECTION:NOTES:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @claude
created: 2026-12-29T23:28:50Z

---

Revisión del 2026-12-29: casi lista. Las fases 1 y 2 están hechas (19 y 20 de diciembre).

Falta: ver una importación real terminada por tipo (película, serie y música) y comprobar que queda como hardlink. Después, marcar los criterios y cerrar.

---
<!-- COMMENTS:END -->
