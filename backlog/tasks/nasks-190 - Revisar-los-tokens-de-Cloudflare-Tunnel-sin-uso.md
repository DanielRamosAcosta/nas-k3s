---
id: NASKS-190
title: Revisar los tokens de Cloudflare Tunnel sin uso
status: To Do
assignee: []
created_date: 2026-12-22 02:19
labels:
  - security
  - cloudflare
dependencies: []
references:
  - https://dash.cloudflare.com/profile/api-tokens
  - NASKS-3
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Hay dos tokens de usuario de Cloudflare, ambos llamados «Cloudflare Tunnel API Token for danielramos.me…», que parecen no usarse. Confirmar si algo los necesita y revocar los que sobren.

## 🎯 Contexto funcional

Son credenciales que pueden cambiar los DNS del dominio y la red de la cuenta. Si nadie las usa, son riesgo sin beneficio. Se vieron el 2026-12-22, al revisar el token de external-dns.

## ⚙️ Contexto técnico

- Están en *My Profile → API Tokens*, con permisos `Zone.DNS`, `Account.Cloudflare One Networks` y dos más que no se han mirado.
- Se crearon el 2025-11-30 con segundos de diferencia: el de las 20:45:24 UTC se usó por última vez el 2025-12-01 y el de las 20:45:29 UTC no se ha usado nunca.
- `ssh.danielramos.me` y `agenthorse.danielramos.me` apuntan al mismo túnel (`cfargotunnel.com`). Hay que comprobar con qué credencial arranca `cloudflared`, que corre fuera de k3s, antes de revocar nada.
- Revocar no se puede deshacer: habría que crear un token nuevo.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Se sabe qué usa cada token, o que no lo usa nada
- [ ] #2 Los que no se usen quedan revocados
- [ ] #3 `ssh` y `agenthorse` siguen funcionando después, también tras reiniciar `cloudflared`
<!-- AC:END -->
