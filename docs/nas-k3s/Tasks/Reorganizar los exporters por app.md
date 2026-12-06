---
title: "Reorganizar los exporters por app"
status: In Progress
priority: 2
labels:
  - monitoring
  - exporters
  - argocd
  - naming
parent:
references: []
created_date: 2026-12-06 20:55
---

## Description

## 📌 TLDR

Cada exporter que vigila una app pasa a formar parte de esa app (misma etiqueta `app`, namespace y módulo Jsonnet). Los exporters sueltos pasan a ser cada uno su propia app. La app `exporters` y las apps `*-exporter` de BD desaparecen.

## 🎯 Contexto funcional

Cohesión: hoy un exporter de immich vive en `monitoring` con `app=exporters`, y los de BD son apps de ArgoCD aparte (`postgres-exporter`, …). Tras el cambio, la Application de ArgoCD de una app incluye su exporter, y el nombre del workload es siempre `<app>-exporter` (excepto `kube-state-metrics` y `scraparr`).

| Hoy (workload · app · ns) | Después (workload · app · ns) |
|---|---|
| postgres-exporter · postgres-exporter · databases | postgres-exporter · postgres · databases |
| couchdb-exporter · couchdb-exporter · databases | couchdb-exporter · couchdb · databases |
| mysqld-exporter · mariadb-exporter · databases | mariadb-exporter · mariadb · databases |
| redis-exporter · valkey-exporter · databases | valkey-exporter · valkey · databases |
| immich-exporter · exporters · monitoring | immich-exporter · immich · media |
| deluge-exporter · exporters · monitoring | deluge-exporter · deluge · arr |
| mc-monitor · exporters · monitoring | minecraft-exporter · minecraft · games |
| node/nut/smartctl/blackbox-exporter, kube-state-metrics, scraparr · exporters · monitoring | mismo workload · app propia · monitoring |

## ⚙️ Contexto técnico

- Módulos movidos junto a su app (`lib/media/immich/immich-exporter.libsonnet`, etc.) y compuestos dentro del objeto de la app en el `main.jsonnet` de su entorno.
- Renombres arrastran Service y ConfigMap `*-config-env`.
- Secretos: `<app>-exporter-sealed-secret` dentro de su app; `<app>-sealed-secret` para los sueltos. Los strict que cambian de nombre/namespace se vuelven a sellar leyendo el Secret descifrado del clúster y canalizándolo a `scripts/encrypt-secret.sh`, sin exponer el valor.
- ArgoCD: las Applications retiradas llevan `resources-finalizer.argocd.argoproj.io` → hay que quitarles el finalizer antes de que el app-of-apps las pode, o borrarían en cascada recursos que absorben las apps nuevas.
- Scraping por anotaciones de Service (`kubernetes-service-endpoints`); `nut-salicru` y `blackbox-*` apuntan por FQDN a Services que no cambian.

## Acceptance Criteria

- [ ] #1 Cada exporter queda con el workload/app/namespace de la tabla; desaparecen las apps `exporters`, `postgres-exporter`, `couchdb-exporter`, `mariadb-exporter` y `valkey-exporter`
- [ ] #2 Los SealedSecrets siguen la convención `<app>-<propósito>-sealed-secret` y los strict que cambian de nombre/namespace están resellados sin exponer valores
- [ ] #3 En VictoriaMetrics cada exporter tiene su target `up == 1` tras el cambio
- [ ] #4 Dashboards y alertas afectados revisados y mostrando datos
- [ ] #5 ArgoCD: apps nuevas Healthy/Synced; las retiradas desaparecen sin borrar recursos vivos; sin recursos huérfanos en `monitoring`

## Implementation Plan

1. **PR A (preparatoria):** las 5 Applications que se retiran (`exporters`, `postgres-exporter`, `couchdb-exporter`, `mariadb-exporter`, `valkey-exporter`) se generan sin `resources-finalizer.argocd.argoproj.io`. Hay que hacerlo vía git: un `kubectl patch` lo revertiría el selfHeal de la app `argocd`. Verificar en vivo que las 5 quedan sin finalizer.
2. **PR B (reorganización + revertir el ajuste temporal de A):** el app-of-apps poda las 5 Applications (sin finalizer → sin cascada) y crea `node-exporter`, `nut-exporter`, `smartctl-exporter`, `blackbox-exporter`, `kube-state-metrics` y `scraparr`. Las apps absorbentes adoptan los recursos que no cambian de nombre/ns (reescriben `argocd.argoproj.io/tracking-id`) y crean los nuevos.
3. **Limpieza manual de huérfanos:** recursos cuyo tracking-id apunta a una app retirada y que ya no existen en manifests: `immich-exporter`/`deluge-exporter` (Deployment, Service, ConfigMap) y `mc-monitor` (Deployment, Service) en `monitoring`, y los SealedSecrets `exporters-{immich,deluge,nut,scraparr}-sealed-secret` (sus Secrets caen por ownerRef); `mysqld-exporter` (Deployment, Service) y `redis-exporter` (Deployment, Service, ConfigMap) en `databases`.
4. **Verificación:** `up == 1` por exporter en VictoriaMetrics, dashboards, estado de ArgoCD y ningún recurso con tracking-id de una app retirada.

## Implementation Notes
