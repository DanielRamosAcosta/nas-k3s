---
title: "Nombrar los contenedores como su workload"
status: In Progress
priority: 3
labels:
  - cleanup
parent:
references:
  - "[[Alinear el código con las convenciones nuevas]]"
created_date: 2026-12-13 20:00
---

## Description

## 📌 TLDR

Últimos retoques de convención, sin efecto funcional: cada contenedor se llama como su workload, y se ordenan volúmenes en Synapse y wger. Solo reinician los pods afectados.

## 🎯 Contexto funcional

- Los nombres de los puertos de los Services salen del nombre del contenedor (`k.util.serviceFor`), así que también cambian. Las IngressRoutes apuntan por número de puerto y el scraping usa las anotaciones de puerto, así que no les afecta.

## ⚙️ Contexto técnico

- Contenedores: `matrix-synapse`, `matrix-mautrix-whatsapp`, `minecraft-router`, `wger-celery-worker`, `wger-celery-beat`.
- Synapse: `/appservice/registration.yaml` con `readOnly: true`; volúmenes en el orden homeserver-yaml, matrix-synapse-sealed-secret, matrix-signing-key-sealed-secret, rendered, media, registration-yaml.
- wger (Deployment `wger`): volúmenes en el orden default-conf, static, media, login-html, custom-py, wger-sso-adapter-py.

## Acceptance Criteria

- [ ] #1 El diff del `tk export` solo contiene los cambios pedidos
- [ ] #2 Matrix, Minecraft y wger quedan `Synced`/`Healthy` y siguen respondiendo

## Implementation Plan

## Implementation Notes
