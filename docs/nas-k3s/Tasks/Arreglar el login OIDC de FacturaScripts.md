---
title: "Arreglar el login OIDC de FacturaScripts"
status: To Do
priority: 2
labels:
  - auth
  - business
parent:
dependencies: []
references:
  - "[[Auditoría de recursos sin uso]]"
created_date: 2026-12-13 12:30
---

## Description

## 📌 TLDR

El login con Authelia en FacturaScripts acaba en 404: la ruta `/oidc/callback` que registra el plugin OIDC desaparece de `routes.json` en cada arranque del pod. Cambiar el callback a `/OidcCallback`, que FacturaScripts genera solo y sobrevive a los reinicios.

## 🎯 Contexto funcional

- Detectado el 2026-12-13: `/OidcLogin` → Authelia → `GET /oidc/callback?code=…` devuelve **404** (2 intentos ese día, los únicos callbacks en 30 días).
- Último login correcto: 2026-07-12 16:38 UTC, el día del hardening del plugin, cuando se ejecutó `Plugins::deploy()` a mano con los plugins cargados. Desde entonces ningún pod ha conservado la ruta.

## ⚙️ Contexto técnico

- El plugin OIDC es propio (v0.2, en el hostPath `/data/facturascripts/plugins`); core 2026.72.
- El plugin añade `/oidc/callback` en su `Init`, pero FacturaScripts no inicializa plugins en la URL `/deploy`. `/deploy` es el startup probe y `Dinamic/` no persiste, así que cada pod nuevo regenera `MyFiles/routes.json` sin esa ruta (el actual, el 2026-12-08 15:14 UTC: tiene `/OidcCallback` y `/OidcLogin`, no `/oidc/callback`). Reloader reinicia el pod con cualquier cambio de ConfigMap/Secret, así que el arreglo manual (desactivar/reactivar el plugin) dura poco.
- Arreglo propuesto:
  1. Localizar el repo fuente del plugin (no editarlo solo en el pod).
  2. `OidcHelper::getCallbackUrl()` → `/OidcCallback`; quitar de `Init.php` los `addRoute` de `/oidc/callback` y `/login`.
  3. Authelia: `redirect_uri` `https://facturas.danielramos.me/OidcCallback`, con las dos URIs durante la transición.
- De paso, en el cliente de Authelia: quitar `access_token_signed_response_alg: RS256`, que provoca el aviso de `audience` al arrancar (el plugin manda el access token tal cual a `/userinfo` y no lo necesita en JWT).

## Acceptance Criteria

- [ ] #1 El login OIDC de FacturaScripts funciona de principio a fin
- [ ] #2 Sigue funcionando tras reiniciar el pod de FacturaScripts
- [ ] #3 Authelia ya no avisa de `audience` para FacturaScripts al arrancar

## Implementation Plan

## Implementation Notes
