---
id: NASKS-155
title: Reordenar volúmenes y clientes OIDC de Authelia
status: Done
assignee: []
created_date: 2026-12-13 18:30
labels:
  - auth
  - cleanup
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Cambio cosmético en Authelia, sin efecto funcional: reordenar los volúmenes del Deployment y los clientes OIDC.

## 🎯 Contexto funcional

- Solo legibilidad: el orden de los volúmenes y de los clientes no cambia el comportamiento.

## ⚙️ Contexto técnico

- `lib/auth/authelia/authelia.libsonnet`: `withVolumes` en el orden configuration, rendered (emptyDir), sealedJwksKey, usersDatabasePublic.
- `lib/auth/authelia/authelia.config.yml`: `identity_providers.oidc.clients` en el orden Immich, SFTPGo, Jellyfin, Grimmory, Seerr, Grafana, ArgoCD, FacturaScripts, Synapse, ArgoCD CLI, wger.
- Cambian el pod template y el ConfigMap, así que Authelia se reinicia una vez.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Volúmenes y clientes en el orden pedido, sin cambiar su contenido
- [x] #2 Authelia arranca sana tras el reinicio y el login OIDC sigue funcionando
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #476 (`c079f5a`).

- Los clientes se reordenaron moviendo bloques enteros: el fichero tiene exactamente las mismas líneas (comparadas ordenadas), solo en otro orden. El diff del `tk export` solo mueve el emptyDir `rendered` en el Deployment y los bloques del ConfigMap.
- Authelia se reinició una vez: `Startup complete` y sin errores en Loki, solo el aviso de siempre de `access_control`. La Application está `Synced`/`Healthy`.
- Login OIDC verificado en Immich por el usuario, ya con el orden de clientes posterior de NASKS-158 (Alinear el código con las convenciones nuevas).
<!-- SECTION:NOTES:END -->
