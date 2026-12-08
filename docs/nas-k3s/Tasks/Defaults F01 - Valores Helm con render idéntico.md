---
title: "Defaults F01 - Valores Helm con render idéntico"
status: To Do
priority: 3
labels: [defaults, helm]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: []
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 1
---

## Description

## 📌 TLDR

Quitar los valores A de los charts Helm cuyo render es idéntico sin ellos.

## 🎯 Contexto funcional

Lo más asequible: cero cambio en los manifiestos. Sirve para estrenar el flujo de la auditoría sin riesgo.

## ⚙️ Contexto técnico

- traefik: los 14 A (`metrics`, `ports.metrics`, `ports.websecure`, `ingressClass`, `providers.kubernetesIngress`, …).
- crowdsec: `tls`, `lapi.replicas`, `lapi.metrics`, `agent.persistentVolume.config`.
- reloader: `watchGlobally`. argocd: `externalRedis.port`, `configs.rbac.scopes`.
- `scripts/encrypt-secret.sh`: quitar `--controller-namespace kube-system`.
- Prueba: diff de `tk export` antes/después vacío; ArgoCD Synced sin rollouts.

## Acceptance Criteria

- [ ] #1 Diff de `tk export` antes/después vacío
- [ ] #2 Una PR desplegada; ArgoCD Synced y ningún rollout provocado
- [ ] #3 `encrypt-secret.sh` sella correctamente un valor de prueba
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
