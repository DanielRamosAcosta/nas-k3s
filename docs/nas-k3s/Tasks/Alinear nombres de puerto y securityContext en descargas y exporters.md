---
title: "Alinear nombres de puerto y securityContext en descargas y exporters"
status: In Progress
priority: 3
labels: [refactor, monitoring, arr]
parent:
references: []
created_date: 2026-12-06 23:00
---

## Description

## 📌 TLDR

Alineaciones sin efecto funcional: los puertos se nombran por su papel (`metrics` en exporters, `http` en apps web) y `runAsUser`/`runAsGroup` pasan al securityContext del pod en slskd y smartctl-exporter.

## 🎯 Contexto funcional

Homogeneizar convenciones entre apps para que los manifiestos se lean igual en todas.

## ⚙️ Contexto técnico

- Puerto `metrics`: node-exporter (`node-exporter`), smartctl-exporter (`smartctl`), nut-exporter (`nut`), blackbox-exporter (`http`), kube-state-metrics (`http-metrics`).
- Puerto `http`: deluge (`web`), jdownloader (`web`).
- Los Services pasan a `<contenedor>-metrics` / `<contenedor>-http`. Nada los referencia por nombre: los jobs estáticos de VictoriaMetrics usan host:puerto y `kubernetes-service-endpoints` usa la anotación `prometheus.io/port`; el nombre de puerto solo se usa para el apiserver.
- `spec.template.spec.securityContext.runAsUser/runAsGroup`: slskd (1000/100) y smartctl-exporter (0/0). En smartctl, `privileged` y `readOnlyRootFilesystem` se quedan en el contenedor.

## Acceptance Criteria

- [ ] #1 Exporters con puerto `metrics` y deluge/jdownloader con puerto `http`; Services `<contenedor>-metrics` / `<contenedor>-http`
- [ ] #2 slskd y smartctl-exporter con `runAsUser`/`runAsGroup` en el securityContext del pod
- [ ] #3 Todos los pods arrancan
- [ ] #4 VictoriaMetrics sigue recogiendo node, smartctl, nut (`nut-salicru`), las sondas blackbox y kube-state-metrics
- [ ] #5 Deluge y jdownloader siguen accesibles

## Implementation Plan

1. Renombrar los `containerPort` y mover el securityContext en las libsonnet.
2. `git grep` de referencias a los nombres viejos (puertos y Services): ninguna. Los IngressRoute no aplican: deluge y jdownloader solo tienen Service ClusterIP.
3. Diff de `tk export` antes/después: solo cambian los nombres de puerto (contenedor + Service) y la posición del securityContext.
4. Foto previa de VictoriaMetrics: los 8 targets a `up=1`.

## Implementation Notes
