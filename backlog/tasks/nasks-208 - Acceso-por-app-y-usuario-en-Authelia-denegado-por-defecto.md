---
id: NASKS-208
title: Acceso por app y usuario en Authelia, denegado por defecto
status: Done
assignee: []
created_date: '2027-01-01T15:16:30Z'
updated_date: '2027-01-01T15:37:04Z'
field_updated_at:
  status: '2027-01-01T15:37:04.332Z'
  content: '2027-01-01T15:37:04.332Z'
labels:
  - authelia
  - security
  - jellyfin
dependencies: []
references:
  - >-
    https://www.authelia.com/configuration/identity-providers/openid-connect/provider/#authorization_policies
priority: high
ordinal: 97000
workflow_history:
  - at: '2027-01-01T15:16:30Z'
    status: To Do
  - at: '2027-01-01T15:16:57Z'
    from: To Do
    status: In Progress
  - at: '2027-01-01T15:29:34Z'
    checked: {ac: [1, 3, 5]}
  - at: '2027-01-01T15:37:04Z'
    from: In Progress
    status: Done
    checked: {ac: [2, 4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Cada usuario de Authelia solo puede entrar en las apps que se le habilitan una a una; por defecto, en ninguna. Además, Jellyfin deja de aceptar contraseñas desde fuera.

## 🎯 Contexto funcional

Hasta ahora, cualquier usuario de Authelia podía autenticarse ante todas las apps con SSO. Al dar de alta a gente de fuera de la familia hace falta decidir qué puede usar cada persona.

Jellyfin conservaba un segundo acceso con contraseña, con el formulario oculto pero activo, que se saltaría esos permisos. Solo deben quedar Authelia y el acceso rápido.

## ⚙️ Contexto técnico

- Authelia ofrece `authorization_policies` para OIDC, una por cliente. `access_control` no se aplica a OIDC, y un cliente sin política permite a todos los usuarios.
- La política solo se evalúa al iniciar sesión: retirar un permiso no cierra las sesiones abiertas ni borra la cuenta en la app.
- El permiso se declara en cada usuario y el DSL genera las políticas, con `deny` por defecto.
- Jellyfin no tiene un ajuste global para desactivar las contraseñas. Se bloquean en Traefik las rutas `/Users/AuthenticateByName` y `/Users/<id>/Authenticate`, que Authelia y el acceso rápido no usan.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Un usuario sin apps asignadas no puede entrar en ninguna app con SSO
- [x] #2 Cada usuario entra solo en las apps que tiene declaradas
- [x] #3 Una app con SSO nueva no compila o nace cerrada si nadie tiene permiso
- [x] #4 Jellyfin rechaza desde fuera cualquier login con contraseña y sigue aceptando Authelia y el acceso rápido
- [x] #5 La guía de alta de usuario explica cómo dar y retirar accesos
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
# Acceso por app y usuario en Authelia, denegado por defecto

**Situación actual:** ningún cliente OIDC tiene `authorization_policy`, así que cualquier usuario de Authelia puede autenticarse ante las 11 apps con SSO. El único grupo es `admins` y solo da rol de administrador en Grafana y Securo.

## Qué dice Authelia (4.39.28)
- Lo adecuado son las `authorization_policies` de OIDC, una por app. `access_control` no se aplica a OIDC, y no usamos forward-auth: se queda como está.
- No hay un «denegar» global: un cliente sin política permite a todos. Ese valor por defecto lo tiene que poner nuestro DSL.
- Solo se evalúa al iniciar sesión: quitar un permiso no cierra las sesiones abiertas ni borra la cuenta en la app.

## Diseño recomendado
- **El permiso se escribe en el usuario:** `HECTOR(apps = setOf(IMMICH, JELLYFIN, SEERR, SFTPGO, GRIMMORY))`. `apps` es obligatorio y un conjunto vacío significa sin acceso a nada.
- **Nuevo enum `SsoApp`** en el paquete de Authelia, con el `clientId`. `OidcClient` lo exige, así que una app nueva nace cerrada. Un enum evita referencias cruzadas entre los `object` de las apps.
- **Se genera una política por app:** `default_policy: deny` y una regla `two_factor` con `user:<nombre>` por cada autorizado. Los sujetos van como lista de listas, porque el segundo nivel significa «Y».
- **Sin grupos por app** (`group:immich`): dan lo mismo con más piezas. `admins` se queda solo para roles dentro de las apps.
- Dani tiene `SsoApp.entries`. Así ninguna política queda sin reglas, algo que Authelia rechaza al arrancar.

## Permisos iniciales (decididos)
- **Alex y Ana:** Immich, Jellyfin, Seerr, SFTPGo, Grimmory, FacturaScripts.
- **Cris, Gabriel y Héctor:** Immich, Jellyfin, Seerr, SFTPGo, Grimmory.
- Héctor no tiene cuenta en SFTPGo: se crea a mano con una carpeta personal vacía, sin nada compartido. Según la guía de alta, en Grimmory también hay que crearla.
- Navidrome, wger, Securo, Matrix y Grafana quedan solo para Dani.

## Pasos
1. Crear la tarea en Backlog con la skill `create-task`.
2. Añadir `SsoApp`, `apps` en `AutheliaUsers.kt`, el modelo y la generación de políticas; adaptar los 11 clientes.
3. Tests: un usuario sin apps no sale en ninguna política, y todo cliente tiene una con `deny` por defecto.
4. Validar con `authelia config validate` en Docker, `spotlessCheck`, `detekt test` y `golden-master.sh` (solo debe cambiar `authelia`).
5. **Desplegar** con `/deploy` y crear las cuentas de Héctor en SFTPGo y, si hace falta, en Grimmory.
6. Comprobar que Héctor entra en una app permitida y recibe `access_denied` en otra (p. ej. FacturaScripts), que Dani entra en ambas, y que Loki no muestra rechazos inesperados.
7. Actualizar la guía de alta de usuario: añadir `apps` y cómo retirar un acceso (permiso, sesión y cuenta).

## Jellyfin sin contraseñas (segunda PR)
- Jellyfin no tiene un ajuste global para desactivarlas. Se bloquean en Traefik las dos rutas que las aceptan: `/Users/AuthenticateByName` y `/Users/<id>/Authenticate`. Authelia y el acceso rápido usan otras rutas.
- La regla no debe distinguir mayúsculas y debe cubrir barras repetidas o finales: hoy `/users/authenticatebyname` y `//Users/...` también llegan a Jellyfin.
- En los últimos 30 días Loki no muestra ningún login con contraseña, aparte de mis pruebas.
8. Añadir la ruta bloqueada en `Jellyfin.kt`, con un middleware que responda 403, y ampliar `IngressRouteScope` para admitirla.
9. **Desplegar** con `/deploy`.
10. Comprobar que todas las variantes dan 403 y que siguen funcionando Authelia, el acceso rápido y Seerr.

## Fuera de alcance
- Lo que no usa Authelia: Invidious, CouchDB y el mapa de Minecraft.
- La contraseña local de Navidrome: la usan los clientes Subsonic. Se queda como está y a Héctor no se le da ninguna.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #663: cada usuario declara sus `apps` y el DSL genera una política por cliente, con `deny` por defecto. Probado con un Authelia local y las mismas políticas (con `one_factor`): cada usuario entra solo en sus apps, y uno sin apps recibe `access_denied` en todas.

PR #664: Traefik deja de publicar las rutas de contraseña de Jellyfin y responde 404, también con mayúsculas, barras repetidas o finales y letras codificadas. Comprobado en producción; las rutas de Authelia y del acceso rápido siguen llegando a Jellyfin.

Pendiente: crear la cuenta de Héctor en SFTPGo (carpeta vacía) y en Grimmory, y probar con inicios de sesión reales.

Cuenta de Héctor creada en SFTPGo (carpeta propia vacía, sin contraseña). En Grimmory no hace falta: se crea sola en el primer login, solo con la biblioteca Compartida. Dani ha iniciado sesión con las políticas nuevas en SFTPGo y Grimmory. Pendiente: login de Dani en Jellyfin y prueba de Héctor.

Dani confirma que en Jellyfin funcionan Authelia y el acceso rápido. Se cierra con su visto bueno; la prueba de Héctor con su propia cuenta queda para después.
<!-- SECTION:NOTES:END -->
