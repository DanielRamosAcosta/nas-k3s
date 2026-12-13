---
title: "Alinear el código con las convenciones nuevas"
status: In Progress
priority: 3
labels:
  - cleanup
parent:
references:
  - "[[Reordenar volúmenes y clientes OIDC de Authelia]]"
created_date: 2026-12-13 19:30
---

## Description

## 📌 TLDR

Alinear varios módulos con la convención del código nuevo. Casi todo es cosmético; solo Matrix y Minecraft tienen efecto funcional, porque renombran workloads.

## 🎯 Contexto funcional

- Renombrar los workloads de Matrix (`matrix-synapse`, `matrix-mautrix-whatsapp`) y de Minecraft (`minecraft-router`, `minecraft-squaremap`) cambia sus Services: hay que actualizar las URLs internas entre Synapse y el bridge.

## ⚙️ Contexto técnico

1. ServiceAccounts: `serviceAccountName` en Alloy y VictoriaMetrics; sin `automountServiceAccountToken: true` en kube-state-metrics.
2. VictoriaMetrics: `regex: "true"` entre comillas.
3. Volúmenes: Loki `[data, configuration]`, VictoriaMetrics `[data, configuration, sealedSecretLicense]`.
4. envsubst: `${VAR}` en `immich.config.json` e `invidious.config.json`.
5. CronJobs: sin `successfulJobsHistoryLimit: 3` en FacturaScripts y minecraft-backup; contenedor `myfiles-backup` en FacturaScripts.
6. wger: un ConfigMap por fichero con `u.configMap.forFile` y `u.volumeMount.fromFile`.
7. Matrix: renombrados Deployment, Service e IngressRoute; `homeserver.yaml` con `forFile`/`fromFile`; `registration.yaml` con el patrón `render-config` + emptyDir `rendered`.
8. Minecraft: renombrados mc-router y squaremap; nginx de squaremap con `forFile`/`fromFile`; sin `runAsNonRoot` a nivel de pod en el StatefulSet.
9. Argo CD: destino `kube-system` para las Applications de reloader y sealed-secrets.
10. Authelia: clientes OIDC en el orden Immich, SFTPGo, Jellyfin, Grimmory, Seerr, Grafana, FacturaScripts, wger, Synapse, ArgoCD, ArgoCD CLI.

## Acceptance Criteria

- [ ] #1 El diff del `tk export` solo contiene los cambios pedidos
- [ ] #2 Todas las Applications afectadas quedan `Synced`/`Healthy` y sin recursos huérfanos con los nombres antiguos
- [ ] #3 Matrix: Synapse responde y el bridge de WhatsApp conecta con Synapse
- [ ] #4 Minecraft: mc-router enruta al servidor y el mapa de squaremap carga
- [ ] #5 wger, Loki, VictoriaMetrics, Alloy, immich e invidious siguen sanos

## Implementation Plan

## Implementation Notes
