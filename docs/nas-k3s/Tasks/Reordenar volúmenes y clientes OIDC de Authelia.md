---
title: "Reordenar volúmenes y clientes OIDC de Authelia"
status: In Progress
priority: 3
labels:
  - auth
  - cleanup
parent:
references: []
created_date: 2026-12-13 18:30
---

## Description

## 📌 TLDR

Cambio cosmético en Authelia, sin efecto funcional: reordenar los volúmenes del Deployment y los clientes OIDC.

## 🎯 Contexto funcional

- Solo legibilidad: el orden de los volúmenes y de los clientes no cambia el comportamiento.

## ⚙️ Contexto técnico

- `lib/auth/authelia/authelia.libsonnet`: `withVolumes` en el orden configuration, rendered (emptyDir), sealedJwksKey, usersDatabasePublic.
- `lib/auth/authelia/authelia.config.yml`: `identity_providers.oidc.clients` en el orden Immich, SFTPGo, Jellyfin, Grimmory, Seerr, Grafana, ArgoCD, FacturaScripts, Synapse, ArgoCD CLI, wger.
- Cambian el pod template y el ConfigMap, así que Authelia se reinicia una vez.

## Acceptance Criteria

- [ ] #1 Volúmenes y clientes en el orden pedido, sin cambiar su contenido
- [ ] #2 Authelia arranca sana tras el reinicio y el login OIDC sigue funcionando

## Implementation Plan

## Implementation Notes
