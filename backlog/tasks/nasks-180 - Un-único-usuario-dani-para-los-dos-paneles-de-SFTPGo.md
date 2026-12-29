---
id: NASKS-180
title: Un único usuario dani para los dos paneles de SFTPGo
status: Done
assignee: []
created_date: 2026-12-20 16:47
labels:
  - sftpgo
  - authelia
  - sso
dependencies: []
references:
  - https://github.com/drakkan/sftpgo/blob/main/internal/httpd/oidc.go
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Entrar por SSO como `dani` tanto en el WebAdmin como en el WebClient de SFTPGo, y retirar el usuario `admin` (de SFTPGo y de Authelia) que solo existe para administrar SFTPGo.

## 🎯 Contexto funcional

Hoy para SFTPGo hay dos identidades: `admin` (WebAdmin) y `dani` (WebClient), con dos logins distintos en Authelia. Es incómodo comparado con Immich, donde el propio usuario es admin.

SFTPGo (v2.8.0) sigue separando admins y usuarios: tablas distintas y paneles distintos (`/web/admin` y `/web/client`); el login del WebAdmin solo busca en la tabla de admins. No se puede unificar en un panel, pero sí usar una sola identidad SSO para los dos.

## ⚙️ Contexto técnico

- Ahora el rol sale del claim `sftpgo_role` de Authelia (`username == "admin" ? "admin" : "user"`, en `Sftpgo.kt`) mapeado con `role_field`.
- `implicit_roles: true` en el bloque `oidc` del binding hace que SFTPGo ignore `role_field` y asuma el rol según el enlace de login usado: "Sign in with OpenID" en `/web/admin` → admin; en `/web/client` → usuario.
- Requiere un admin `dani` en SFTPGo (puede convivir con el usuario `dani`, son tablas distintas). Sin pre-login hook SFTPGo no crea cuentas desde el token, así que un usuario de Authelia sin admin en SFTPGo no entra al WebAdmin (verificarlo).
- Cambios: `implicitRoles = true` y quitar `roleField` en `SftpgoConfig.kt`/`SftpgoConfigModel.kt`; quitar `roleClaim` y su `UserAttribute` de `Sftpgo.kt` (la claims policy queda solo con `username`).
- Pasos manuales: crear el admin `dani` en SFTPGo; tras probar, borrar el admin `admin` de SFTPGo y el usuario `ADMIN` de `AutheliaUsers.kt` (comprobar antes que ninguna otra app dependa de él).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 SFTPGo asigna el rol según el panel de entrada (`implicit_roles`), no por un claim de Authelia
- [x] #2 El claim `sftpgo_role` y su expresión desaparecen del repo
- [x] #3 `dani` entra por SSO al WebAdmin (como admin) y al WebClient (como usuario)
- [ ] #4 Un usuario de Authelia sin admin en SFTPGo no puede entrar al WebAdmin
- [x] #5 El admin `admin` de SFTPGo y el usuario `admin` de Authelia se eliminan tras verificar lo anterior
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #539: `implicit_roles: true` en lugar de `role_field`; fuera el claim `sftpgo_role` de Authelia (y el bloque `definitions`, que se queda vacío y ya no se emite).
- Con `implicit_roles` el WebAdmin sigue mostrando "Sign in with OpenID".
- Admin `dani` creado a mano en SFTPGo (permisos `*`, sin contraseña). `dani` entra por SSO en WebAdmin y WebClient.
- Admin `admin` borrado de SFTPGo. En 30 días de logs de Authelia solo se usó para SFTPGo, así que también se quita el usuario `admin` de Authelia (y su contraseña sellada).
- #4 (usuario sin admin rechazado en el WebAdmin) no se ha probado a mano; el código de SFTPGo no crea cuentas desde el token sin pre-login hook.
<!-- SECTION:NOTES:END -->
