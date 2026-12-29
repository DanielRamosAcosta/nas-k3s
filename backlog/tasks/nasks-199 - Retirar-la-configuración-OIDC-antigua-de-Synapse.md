---
id: NASKS-199
title: Retirar la configuración OIDC antigua de Synapse
status: Done
assignee: []
created_date: 2026-12-29 21:06
labels:
  - matrix
  - synapse
  - oidc
  - authelia
dependencies:
  - NASKS-198
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Retirar el cliente OIDC `synapse` y los secretos que Synapse dejó de usar al delegar el login en Matrix Authentication Service (MAS).

## 🎯 Contexto funcional

Desde el paso a MAS, Synapse ya no inicia sesión contra Authelia. Su cliente OIDC y sus secretos siguen declarados sin uso. Es la fase 5 del plan de NASKS-198 (Desplegar Matrix Authentication Service para soportar Element X). Se adelanta por decisión de Dani, sin esperar unos días.

## ⚙️ Contexto técnico

- **Authelia:** cliente `synapse` y `SYNAPSE_CLIENT_SECRET_DIGEST`.
- **Synapse:** `OIDC_CLIENT_SECRET`, `REGISTRATION_SHARED_SECRET` y `registration_shared_secret_path`.
- **Vuelta atrás a la configuración sin MAS:** habría que revertir también este cambio.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Ya no existen el cliente OIDC `synapse` ni su digest en Authelia
- [x] #2 Synapse ya no tiene `OIDC_CLIENT_SECRET` ni `registration_shared_secret`
- [x] #3 Tras desplegar, se puede entrar en Element X y en Element Web, y WhatsApp funciona en ambos sentidos
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Quitar el cliente, el digest, los dos secretos y la opción de configuración.
2. Comprobar con `scripts/golden-master.sh` que solo cambian `authelia` y `matrix`.
3. **Desplegar** con `/deploy`.
4. Verificar los pods, los logs y los inicios de sesión.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado el 2026-12-29 en la PR #597. Dani dio el OK.

- Solo cambiaron los manifiestos de `authelia` y `matrix`. Ambos pods arrancaron sin errores.
- El Secret de Synapse conserva únicamente `macaroon_secret_key`.
- Para volver a la configuración sin MAS hay que revertir la #597 junto con #593, #594 y #595. No se ha probado.
<!-- SECTION:NOTES:END -->
