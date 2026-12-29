---
id: NASKS-141
title: Defaults F14 - Migrar Promtail a Alloy
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - monitoring
  - loki
dependencies:
  - NASKS-140
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 14
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Sustituir Promtail 3.6 (fin de vida desde 2026-03-02) por Grafana Alloy.

## 🎯 Contexto funcional

Problema real 8: Promtail ya no recibe soporte. Las B de promtail de la auditoría (`/host/var/log`, clave del ConfigMap) se resuelven aquí.

## ⚙️ Contexto técnico

- Nuevo `lib/monitoring/alloy/` con la misma recogida (pods, etiquetas `namespace`/`pod`/`container`/`service_name`).
- Evitar la duplicación de ingesta al releer los logs (posición inicial).
- Retirar `lib/monitoring/promtail/`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Alloy recoge los logs de todos los pods con las mismas etiquetas
- [x] #2 Sin duplicados ni huecos en Loki durante el cambio
- [x] #3 Promtail retirado
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `lib/monitoring/alloy/` (DaemonSet `alloy` v1.22.0, app propia) con `config.alloy` que replica los tres jobs de Promtail: pods (`discovery.kubernetes` + `discovery.relabel` + `loki.source.file` con `file_match` + `loki.process`), journal (`loki.source.journal` + `loki.relabel`) y samba (`loki.source.file`).
2. Traspaso de posiciones con `legacy_positions_file`/`legacy_position` apuntando al `positions.yaml` de Promtail, manteniendo `/var/log` del host en `/host/var/log` para que las rutas (y la etiqueta `filename`) sean idénticas. Alloy y la retirada de Promtail en la misma PR.
3. Posiciones propias en hostPath `/data/alloy`. Quitar los ajustes de migración en una segunda PR.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #436 (`e0c898b`): Alloy sustituye a Promtail. `config.alloy` solo lleva lo que difiere de los defaults: el `batch_wait`/`batch_size`/backoff de Loki que ya teníamos, `max_age: 24h` del journal y `path` del journal bajo `/host`. Args: `run <config> --server.http.listen-addr=0.0.0.0:12345 --storage.path=/var/lib/alloy/data`. Hace falta el listen-addr, porque por defecto escucha en `127.0.0.1` y así no hay probes ni scrape; al sobrescribir el `Cmd` hay que repetir la ruta del config y el `storage.path`. ClusterRole: solo `pods` get/list/watch (sobran `nodes`/`services`). `/var/log` se monta read-only, porque Alloy ya no escribe ahí. Sigue `privileged` y root (la imagen no define `User`), como Promtail. Se retiran el módulo de Promtail, su versión y el grupo de Renovate `grafana-loki`. README actualizado.
- PR #437 (`2a2a2d1`): fuera `legacy_positions_file`/`legacy_position`. Solo sirven en el primer arranque, y si `/data/alloy` se perdiera reanudarían desde offsets viejos de Promtail.
- Cambio de comportamiento intencionado: el `__path__` de pods pasa de `/host/var/log/pods/*<uid>/*/*.log` a `*<uid>/<container>/*.log`. El glob antiguo hacía que cada contenedor de un pod multicontenedor leyera los ficheros de **todos** sus contenedores. Así se duplicaban streams con el `container` equivocado (p. ej. `container="render-config"` con `filename=…/immich/0.log`). Las etiquetas son las mismas; solo desaparecen esos streams duplicados.
- Simplificaciones respecto a Promtail: fuera la regla `keep` sobre `__journal__systemd_unit` sin regex (con la regex por defecto `(.*)` no filtra nada) y el `replacement: '$1'` (es el default). No hay field selector por nodo (`HOSTNAME`), porque el clúster tiene un solo nodo.
- B del informe: `/host/var/log` **se mantiene** a propósito. Es lo que permite el traspaso de posiciones por ruta exacta y deja la etiqueta `filename` idéntica, así que las líneas solapadas se deduplican en Loki. La B de la clave del ConfigMap ya no aplica: Alloy usa `/etc/alloy/config.alloy`, su ruta por defecto.
- Grafana: ningún dashboard (Main, Arr-stuff, Immich, NAS Vanity) ni alerta filtra por `job="promtail"`, por métricas `promtail_*` ni por etiquetas propias de Promtail. No hay nada que arreglar.
- Pruebas: DaemonSet Ready sin reinicios y `/-/ready` 200, con los 8 componentes healthy. Apps `alloy`/`loki` Synced/Healthy. La Application `promtail` no existía (Promtail vivía en la app `loki`, que podó DS/CM/SA/RBAC sin tocar nada más). Etiquetas en Loki antes y después: `container, filename, job, level, namespace, pod, service, service_name, source, stream`, y `__stream_shard__` de Loki, que ya existía. `level` sigue presente (debug/info/warn/error). Están todos los namespaces con actividad (auth solo loguea unas pocas líneas por hora). Hay logs en los minutos 17:00 y 17:01 UTC del cambio, sin hueco. Pods y samba reanudaron desde las posiciones de Promtail: solo se leyeron líneas nuevas (decenas por fichero), sin relectura. Tras el reinicio por #437, Alloy reanudó desde `/data/alloy` sin rechazos de Loki. Sin errores en sus logs.
- **Pendiente (AC #2): duplicados en el journal.** La conversión del cursor del journal funcionó (`cursor-systemd-journal` → `cursor-loki.source.journal.journal`), pero Alloy v1.22.0 la escribe con `labels: '{}'` y el tailer la busca con `labels: ""`. No la encontró y arrancó desde `max_age` (24 h). Loki rechazó por `entry too far behind` todo lo anterior a ~16:00 UTC (22 971 entradas). Las ~7,7k de 16:00–17:00 UTC se ingirieron otra vez con etiquetas y timestamps idénticos. En consultas de logs no se ven (Loki deduplica), pero en métricas `count_over_time({job="systemd-journal"})` esa hora cuenta doble (p. ej. 4 en lugar de 2 en una ventana de 20 s). No tiene arreglo sin borrar también los originales. Es un efecto puntual de la migración y no se repite: el cursor propio ya se guarda bien. Los logs de pods y samba no se ven afectados. Queda en `In Progress` hasta que se acepte este residual.
- Cierre aceptado por el usuario: la hora del journal duplicada (16:00–17:00 UTC del 2026-12-08, ~7,7k líneas) se asume; solo afecta a métricas tipo `count_over_time` de esa hora y desaparece con la retención de 30 días (2027-01-07).
<!-- SECTION:NOTES:END -->
