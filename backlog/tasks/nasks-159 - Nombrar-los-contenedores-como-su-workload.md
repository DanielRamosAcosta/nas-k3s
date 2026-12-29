---
id: NASKS-159
title: Nombrar los contenedores como su workload
status: Done
assignee: []
created_date: 2026-12-13 20:00
labels:
  - cleanup
dependencies: []
references:
  - NASKS-158
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Últimos retoques de convención, sin efecto funcional: cada contenedor se llama como su workload, y se ordenan volúmenes en Synapse y wger. Solo reinician los pods afectados.

## 🎯 Contexto funcional

- Los nombres de los puertos de los Services salen del nombre del contenedor (`k.util.serviceFor`), así que también cambian. Las IngressRoutes apuntan por número de puerto y el scraping usa las anotaciones de puerto, así que no les afecta.

## ⚙️ Contexto técnico

- Contenedores: `matrix-synapse`, `matrix-mautrix-whatsapp`, `minecraft-router`, `wger-celery-worker`, `wger-celery-beat`.
- Synapse: `/appservice/registration.yaml` con `readOnly: true`; volúmenes en el orden homeserver-yaml, matrix-synapse-sealed-secret, matrix-signing-key-sealed-secret, rendered, media, registration-yaml.
- wger (Deployment `wger`): volúmenes en el orden default-conf, static, media, login-html, custom-py, wger-sso-adapter-py.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El diff del `tk export` solo contiene los cambios pedidos
- [x] #2 Matrix, Minecraft y wger quedan `Synced`/`Healthy` y siguen respondiendo
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #484 (`793c2cd`).

- El diff del `tk export` solo toca los 6 Deployments y los nombres de puerto de 3 Services (`matrix-synapse-http`/`-metrics`, `matrix-mautrix-whatsapp-appservice`, `minecraft-router-minecraft`).
- matrix, minecraft y wger `Synced`/`Healthy`. Synapse, wger y el mapa responden 200, y `minecraft-router` conserva su IP externa.
- El bridge nuevo conectó con Synapse y con WhatsApp; el pod viejo recibió "stream replaced" durante el relevo, lo normal en un rolling update.
- Las etiquetas `container`/`service` de Loki cambian con el nombre del contenedor: las consultas que filtren por los nombres antiguos (`synapse`, `mautrix-whatsapp`, `mc-router`, `celery-*`) dejan de encontrar logs nuevos.
<!-- SECTION:NOTES:END -->
