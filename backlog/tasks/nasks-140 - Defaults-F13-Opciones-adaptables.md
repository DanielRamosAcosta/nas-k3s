---
id: NASKS-140
title: Defaults F13 - Opciones adaptables
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - defaults
dependencies:
  - NASKS-139
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 13
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Aplicar las B que merecen la pena, una PR por servicio con verificación previa y posterior.

## 🎯 Contexto funcional

Requieren cambiar algo nuestro (ruta, uid…) para usar el default. Excluidas las ⚠ de reorganización del almacenamiento y las no recomendadas del informe.

## ⚙️ Contexto técnico

- immich: quitar `machineLearning` entero (default `http://immich-machine-learning:3003`). Prueba: búsqueda inteligente.
- minecraft-backup: `args: ['now']`, sin `BACKUP_INTERVAL`/`INITIAL_DELAY`. Prueba: backup restic.
- grafana: datasources en `/etc/grafana/provisioning/datasources`, sin `GF_PATHS_PROVISIONING`. Prueba: UIDs intactos (MCP `P8E80F9AEF21F6940`).
- beets: `/data/beets/data` en `/config`, renombrar `musiclibrary.blb` → `library.db` con el pod parado.
- mc-router: uid 65532 de la imagen. Prueba: conexión al servidor.
- node-exporter: solo `/`→`/host` + `--path.rootfs`. Prueba: series `node_*` antes/después.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Cada cambio con su verificación previa y posterior registrada
- [x] #2 Pasos manuales en el NAS (beets) documentados
- [x] #3 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #4 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Una PR por servicio (squash merge, revertible por separado), desplegar y verificar cada una antes de la siguiente: immich → minecraft-backup → grafana → mc-router → node-exporter → beets. Para beets, copiar la BD en el host antes del merge (ArgoCD con `selfHeal` impide escalar a 0).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **immich** (`e9d1c3f`, #428): fuera el bloque `machineLearning` de `immich.config.json`. El server arranca con `Machine learning server became healthy (http://immich-machine-learning:3003)` (la URL por defecto) y la feature `smartSearch: true`, sin errores de ML en Loki. No se lanzó una búsqueda inteligente por API (requiere sesión).
- **minecraft-backup** (`de46e2a`, #429): es un CronJob, así que aplica. `args: ['now']` (el wrapper `backup` exporta `ONE_SHOT=true`: sin espera inicial, una pasada y sale; el `prune` sigue ejecutándose) y fuera `BACKUP_INTERVAL`/`INITIAL_DELAY`. Prueba: Job manual `minecraft-backup-f13-test` desde el CronJob → `Complete` en 11 s, snapshot restic `7de4c750` guardado `as host minecraft` (confirma también el `RESTIC_HOST` de F06) y `forget --keep-daily 7 --keep-weekly 4 --keep-monthly 6` + prune sin errores. Job borrado después.
- **grafana** (`2651011`, #430): datasources montados en `/etc/grafana/provisioning/datasources` (el `GF_PATHS_PROVISIONING` de la imagen) y fuera nuestra env. En la ruta antigua solo había los `sample.yaml` de upstream (dashboards, alerting, plugins, access-control), así que no había nada más que mover. Los UIDs se mantienen (`P8E80F9AEF21F6940` Loki, `P4169E866C3094E38` VictoriaMetrics), siguen `readOnly` (provisionados) y las consultas a ambos funcionan. El único error en Loki (`Failed to install plugin elasticsearch … permission denied`) ya salía en los pods anteriores.
- **mc-router** (`307109e`, #431): sin `runAsUser: 1000`, corre con el `USER 65532` de la imagen. Pod Ready. Un ping de estado del protocolo Minecraft vía `port-forward` devuelve el MOTD de dormido (`Servidor dormido — conéctate para despertarlo`) sin despertar el server. Los `Failed to read packet … EOF` cada 10 s son la sonda TCP y ya estaban antes (240 en 30 min en el pod anterior).
- **node-exporter** (`02cb16d`, #432) → **revertido** (`84f3b08`, #433). Con solo `/`→`/host` (ro, `HostToContainer` = el `rslave` del README v1.13.1) + `--path.rootfs=/host`, la comparación de `/metrics` antes/después (4245 → 4236 series) perdió las 9 series `node_cpu_core_throttles_total`/`node_cpu_package_throttles_total`. El sysfs propio del contenedor enmascara `/sys/devices/system/cpu/*/thermal_throttle`, que sí existe en `/host/sys`. Lo demás coincidía: 18 `node_filesystem_avail_bytes`, 73 `node_network_receive_bytes_total` (solo cambian vethes por reinicio de pods) y 30 `node_hwmon_temp_celsius`. Tras el revert se vuelve a 4245 series con las 9 de throttling. Alternativa no aplicada: mantener `--path.sysfs=/host/sys` sin volumen propio (lo cubre el montaje de `/`), si se quiere retomar.
- **beets** (`4abc6d3`, #434): `/data/beets/data` montado en `/config` (`BEETSDIR`). Fuera `library` y `statefile` (defaults `library.db` y `state.pickle`), e `import.log` pasa a `/config/beet.log`, porque sigue siendo necesario y ya no hay `/data`. También se actualiza la ruta en `.claude/agents/beets-tagger.md`.
  - Pasos manuales en el NAS: antes del merge, `sudo -u dani cp -a /data/beets/data/musiclibrary.blb /data/beets/data/library.db` (la BD no se modificaba desde el 17-oct, mismo sha256). Escalar a 0 no era opción porque ArgoCD lo revierte con `selfHeal`. Tras verificar, `sudo rm /data/beets/data/musiclibrary.blb`. Kubelet crea `config.yaml` vacío en el host como punto de montaje del subPath.
  - `beet stats` antes y después: 4173 tracks, 343 álbumes, 692 artistas, 151 artistas de álbum, 104.5 GiB. `beet config -d` → `library: library.db`. Sin errores en Loki.
  - Los scripts sueltos `import-flat.sh` / `import-remaining.sh` (one-off de marzo) siguen citando `/data/override.yaml`. Si se reutilizan, cambiar a `/config/`.
- ArgoCD `immich`, `minecraft`, `grafana`, `node-exporter`, `beets` en `Synced/Healthy`.
<!-- SECTION:NOTES:END -->
