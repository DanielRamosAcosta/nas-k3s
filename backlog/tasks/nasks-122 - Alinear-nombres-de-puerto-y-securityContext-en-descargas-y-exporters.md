---
id: NASKS-122
title: Alinear nombres de puerto y securityContext en descargas y exporters
status: Done
assignee: []
created_date: 2026-12-06 23:00
labels:
  - refactor
  - monitoring
  - arr
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Alineaciones sin efecto funcional: los puertos se nombran por su papel (`metrics` en exporters, `http` en apps web) y `runAsUser`/`runAsGroup` pasan al securityContext del pod en slskd y smartctl-exporter.

## 🎯 Contexto funcional

Homogeneizar convenciones entre apps para que los manifiestos se lean igual en todas.

## ⚙️ Contexto técnico

- Puerto `metrics`: node-exporter (`node-exporter`), smartctl-exporter (`smartctl`), nut-exporter (`nut`), blackbox-exporter (`http`), kube-state-metrics (`http-metrics`).
- Puerto `http`: deluge (`web`), jdownloader (`web`).
- Los Services pasan a `<contenedor>-metrics` / `<contenedor>-http`. Nada los referencia por nombre: los jobs estáticos de VictoriaMetrics usan host:puerto y `kubernetes-service-endpoints` usa la anotación `prometheus.io/port`; el nombre de puerto solo se usa para el apiserver.
- `spec.template.spec.securityContext.runAsUser/runAsGroup`: slskd (1000/100) y smartctl-exporter (0/0). En smartctl, `privileged` y `readOnlyRootFilesystem` se quedan en el contenedor.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Exporters con puerto `metrics` y deluge/jdownloader con puerto `http`; Services `<contenedor>-metrics` / `<contenedor>-http`
- [x] #2 slskd y smartctl-exporter con `runAsUser`/`runAsGroup` en el securityContext del pod
- [x] #3 Todos los pods arrancan
- [x] #4 VictoriaMetrics sigue recogiendo node, smartctl, nut (`nut-salicru`), las sondas blackbox y kube-state-metrics
- [x] #5 Deluge y jdownloader siguen accesibles
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Renombrar los `containerPort` y mover el securityContext en las libsonnet.
2. `git grep` de referencias a los nombres viejos (puertos y Services): ninguna. Los IngressRoute no aplican: deluge y jdownloader solo tienen Service ClusterIP.
3. Diff de `tk export` antes/después: solo cambian los nombres de puerto (contenedor + Service) y la posición del securityContext.
4. Foto previa de VictoriaMetrics: los 8 targets a `up=1`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado en #401 (`87d7a14`). Todos los pods afectados (node-exporter, smartctl-exporter, nut-exporter, blackbox-exporter, kube-state-metrics, deluge, jdownloader, slskd) rotaron y están Running/Ready sin reinicios. Services con puertos `*-metrics` / `*-http`.
- `id` dentro de los pods: slskd `uid=1000 gid=100`, smartctl-exporter `uid=0 gid=0`; mismo efecto que antes.
- VictoriaMetrics: los 8 targets siguen a `up=1` (kube-state-metrics y smartctl con las IPs de los pods nuevos); datos frescos de `node_load1`, `smartctl_device_temperature`, `kube_pod_info` y `network_ups_tools_*` (`nut-salicru`, última muestra de hace <30 s). `probe_success` idéntico a hace 1 h y a hace 1 día: google OK; `api.radarr.video`, `whisparr.servarr.com` y DNS a 1.1.1.1 fallan como antes (bloqueo LaLiga a IPs de Cloudflare / secuestro de DNS del gateway).
- Deluge: web 8112 → 200 y JSON-RPC responde; daemon 58846 abierto. jdownloader: web 5800 → 200. Sin errores de conexión nuevos en Loki.
- Aparte (ya existía): kube-state-metrics registra errores de RBAC al listar `endpointslices` y `validatingadmissionpolicies(bindings)`.
<!-- SECTION:NOTES:END -->
