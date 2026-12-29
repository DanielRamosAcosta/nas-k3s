---
id: NASKS-148
title: Arreglar el login OIDC de FacturaScripts
status: Done
assignee: []
created_date: 2026-12-13 12:30
labels:
  - auth
  - business
dependencies: []
references:
  - doc-9
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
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
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El login OIDC de FacturaScripts funciona de principio a fin
- [x] #2 Sigue funcionando tras reiniciar el pod de FacturaScripts
- [x] #3 Authelia ya no avisa de `audience` para FacturaScripts al arrancar
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
En lugar de mover el callback a `/OidcCallback` (plan original), arreglar la causa en el arranque del contenedor: reconstruir `Dinamic/` y `routes.json` como el botón "Reconstruir" de AdminPlugins y dejar de usar `/deploy` como probe. Así sobreviven todas las rutas del plugin, no solo el callback.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PRs #467 (`b6bcfe3`) y #468 (`304d497`).

- **Hallazgo extra (seguridad)**: además de `/oidc/callback`, el plugin sobrescribe `/login` con su controlador, que bloquea el login con contraseña en modo solo-OIDC. Esa ruta se perdía igual, así que `/login` apuntaba al `Login` del core y el login con usuario y contraseña estaba abierto, aunque la pantalla solo mostrara el botón de Authelia.
- **Causa**: las dos rutas se registran con `Kernel::addRoutes` en el `Init` del plugin, que solo corre tras `Plugins::init()`. La probe de arranque llamaba a `/deploy`, que se salta `Plugins::init()` y reescribe `routes.json` sin ellas (está documentado como "Lockout gotcha" en el `CLAUDE.md` del repo del plugin, `apps/facturascript/facturascript-oidc`).
- **Arreglo**: antes de Apache, el contenedor reconstruye las rutas en dos pasadas (`deploy`, luego `init` + `deploy`), como el botón "Reconstruir", y la startup probe pasa a `/login`. Hacen falta dos porque en un pod nuevo no existe `Dinamic/` y `Plugins::init()` la necesita: con una sola (#467) el pod nuevo daba 500 en `/login` (el antiguo siguió sirviendo, sin corte). Ya no hace falta pulsar "Reconstruir" a mano.
- **Authelia**: quitado `access_token_signed_response_alg: RS256` del cliente; ya no sale el aviso de `audience`. El JWT de userinfo sigue en RS256.
- **Verificado**: pod nuevo Ready a la primera; `routes.json` con las dos rutas del plugin; el login con contraseña redirige a `/login`; login OIDC con passkey hasta el Dashboard.
- **Por qué `/login` acababa en el `Login` del core** (hipótesis coherente con todo lo observado): al reconstruir, el core elige `Dinamic\Controller\Login` solo si `class_exists()` la encuentra, y guarda esa elección en `routes.json`, que en cada petición pisa las rutas por defecto. Composer recuerda las clases que no encontró durante el proceso (`missingClasses`), así que si se reconstruye en un proceso que buscó la clase antes de que existiera `Dinamic/` (la probe en `/deploy` de un pod nuevo), se guarda el `Login` del core. Por eso hacen falta dos procesos, y el arreglo actual está a la altura correcta.
- **Limpieza posible en el plugin (opcional)**: quitar `Kernel::addRoutes` de `Init.php` y usar lo que el core ya da: `/OidcCallback` sale solo de `Controller/OidcCallback.php` (ya está en `routes.json`) y `/login` se resuelve a `Dinamic\Controller\Login` al reconstruir. Habría que cambiar el `redirect_uri` a `/OidcCallback` en `OidcHelper.php` y en Authelia. Así el callback deja de depender de `Plugins::init()` y sobran la "Lockout gotcha" y la regla de "rebuild solo desde AdminPlugins". `/login` seguiría necesitando la reconstrucción limpia del arranque.
- `/deploy` no es un riesgo: no hace nada si `Dinamic/` existe, y `?action=rebuild` pide token (se puede desactivar con `disable_deploy_actions`).
<!-- SECTION:NOTES:END -->
