---
id: NASKS-201
title: Login OIDC en Navidrome con el plugin oficial
status: Done
assignee: []
created_date: '2026-12-30T00:35:26Z'
updated_date: '2026-12-30T01:03:19Z'
field_updated_at:
  status: '2026-12-30T01:03:19.074Z'
  content: '2026-12-30T01:03:18.970Z'
labels:
  - navidrome
  - oidc
  - authelia
dependencies: []
references:
  - https://github.com/navidrome/oidc-plugin
  - https://github.com/navidrome/navidrome/pull/6763
  - https://github.com/navidrome/navidrome/issues/6833
  - https://github.com/argie-w/Arpeggi-App/issues/57
priority: low
ordinal: 88000
workflow_history:
  - at: '2026-12-30T00:35:26Z'
    status: To Do
  - at: '2026-12-30T00:36:41Z'
    from: To Do
    status: In Progress
  - at: '2026-12-30T00:46:14Z'
    checked: {ac: [2, 3, 4, 8]}
  - at: '2026-12-30T01:03:18Z'
    checked: {ac: [4]}
  - at: '2026-12-30T01:03:19Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Entrar en la web de Navidrome con Authelia usando el plugin OIDC oficial y, cuando funcione bien, quitar el formulario de usuario y contraseña de la web.

## 🎯 Contexto funcional

Navidrome usa hoy login local con contraseña. Desde la 0.66.0 (la versión ya fijada en `Versions.kt`) los plugins pueden añadir un botón "Sign in with X", y el plugin oficial `navidrome/oidc-plugin` lo usa para OpenID Connect.

A 30-12-2026 el plugin está muy verde: v0.0.2, el autor busca mantenedor y hay issues abiertos de login que falla (#5), opciones de "Login Permission" que no aparecen (#4) y logout URL (#7). Por eso la tarea queda en espera hasta que madure.

El OIDC solo cubre la web. Las apps siguen entrando por la API de Subsonic, con contraseña o API key. Arpeggi parece usar token + salt (deducido de su issue #57; es de código cerrado y no está probado), que exige la contraseña real de Navidrome y no admite API keys.

## ⚙️ Contexto técnico

- **Authelia (código)**: `Navidrome` implementa `UsesSso` con un cliente público con PKCE S256, como Grimmory, sin client secret. Redirect: `https://<host>/auth/plugin/oidc-login/authelia/callback`. Scopes: `openid profile email`.
- **Plugin (a mano)**: copiar `oidc-login.ndp`, sin renombrarlo, a `/data/navidrome/data/plugins/` y reiniciar Navidrome. Los plugins vienen habilitados por defecto.
- **Configuración (web de Navidrome, Plugins → OIDC Login)**: se guarda en su base de datos, fuera de git. Issuer, client ID, usuarios permitidos, "Link existing users" activado y "Create new users" desactivado. Se hace con Claude in Chrome, ayudando al usuario; las contraseñas las escribe siempre el usuario.
- **Enlace del usuario**: requiere que el username de Navidrome coincida con el `preferred_username` de Authelia.
- **Quitar el login normal**: `ND_HIDEPASSWORDLOGIN=true` en el código. Solo oculta el formulario: el servidor sigue aceptando contraseñas, que las apps Subsonic necesitan. `/app/#/login?password` lo vuelve a mostrar si Authelia está caída.
- **Descartado**: configurar el plugin con la CLI (`navidrome plugin edit`) desde un init container. Es mucha maquinaria para algo que se configura una vez, y el bug navidrome#6833 hace que activarlo por CLI no se refleje en el login.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Navidrome está declarado como cliente OIDC de Authelia en el código, público y con PKCE, sin client secret
- [x] #2 Se puede entrar en la web de Navidrome con Authelia
- [x] #3 El login con Authelia entra en el usuario existente, que conserva playlists, favoritos y permisos, sin crear un duplicado
- [x] #4 Una vez comprobado que el OIDC funciona bien, la web de Navidrome ya no muestra el login con usuario y contraseña
- [ ] #5 Arpeggi sigue funcionando con la contraseña de Navidrome, que es larga, aleatoria y distinta de la de Authelia
- [x] #6 Los pasos manuales (instalar el plugin y configurarlo en la web) están documentados en backlog/docs/
- [ ] #7 Cualquier usuario de Authelia puede entrar en Navidrome, y se crea en su primer login si no existe
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Declarar el cliente OIDC público en Navidrome.kt y validar con spotless, detekt, tests y golden master.
2. PR, CI y merge; comprobar que Authelia carga el cliente.
3. Copiar oidc-login.ndp v0.0.2 al directorio de plugins y reiniciar Navidrome.
4. Configurar el plugin en la web con Claude in Chrome y probar el login.
5. Si funciona, ND_HIDEPASSWORDLOGIN=true en una segunda PR.
6. Documentar los pasos manuales en backlog/docs/ y borrar el worktree.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
El usuario decide el 30-12-2026 hacerla ya, sin esperar a que madure el plugin (v0.0.2).

Plugin v0.0.2 instalado y configurado a mano; login con Authelia probado con dani, enlazado a su usuario admin. Los issues #4 y #5 del plugin se resolvieron a otro usuario al pasar de Navidrome 0.65 a 0.66. Añadido a lo previsto: el plugin solo puede conectarse a auth.danielramos.me.

El usuario cambia el plugin a "Allow all users" y "Create new users": sustituye al criterio de restringir usuarios.

Cierre aprobado por el usuario el 30-12-2026. Retirado el criterio de esperar a que madure el plugin, al decidir hacerla ya.
Sin comprobar al cerrar: (a) Arpeggi reproduce tras el despliegue con la contraseña de Navidrome, pero no se ha confirmado que esa contraseña sea larga y distinta de la de Authelia; (b) el alta automática está activada, pero nadie sin cuenta ha entrado todavía por primera vez.
<!-- SECTION:NOTES:END -->
