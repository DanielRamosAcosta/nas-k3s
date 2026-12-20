---
title: "Dar de baja a ale del NAS"
status: In Progress
priority: 2
labels: [authelia, immich, sftpgo, storage]
parent:
references: []
created_date: 2026-12-20 16:01
---

## Description

## 📌 TLDR

ale deja de ser usuaria del NAS: quitarla de Authelia, Immich y SFTPGo y borrar sus datos del host. Sus fotos ya están archivadas en `/cold-data/archive/ale-fotos-2026`.

## 🎯 Contexto funcional

El archivo (zip partido, verificado por Dani) contiene su biblioteca de Immich completa: `library/ale` (31.281 ficheros, los mismos que en el zip) y las 635 MOV de Live Photos de `upload/upload/<id>`. No se le debe enviar ningún correo ni comunicación durante la baja.

Inventario (20-12-2026):
- **Authelia**: `ALE` en `AutheliaUsers.kt` + `USER_ALE_PASSWORD`; en BD 1 TOTP, 1 preferencia y 1 identificador opaco.
- **Immich**: usuario `Ale` (31.929 assets). 26 álbumes propios no compartidos y editora, sin fotos, de "Romería Valle de Guerra" (de Alex): borrarla no afecta a nadie.
- **SFTPGo**: usuario `ale` (id 6) + `/cold-data/sftpgo/data/ale` (111G, copia del zip).
- **Host**: `/cold-data/immich/upload/imports/ale` (151G, volcados iCloud/iPhone ya importados).
- **Sin cuenta**: Unix/Samba, Jellyfin, Navidrome, Grafana, Seerr, Synapse, wger, FacturaScripts, Grimmory.

Decisiones:
- `imports/ale` se borra sin cruzarlo con Immich; no se guarda la estructura de álbumes.
- Immich: borrado inmediato (sin los 7 días de gracia), con sus avisos por correo desactivados antes.
- Snapshots de snapper de `immich`/`sftpgo`: caducan solos (~6 meses); solo se borran los `prueba-manual` nº 1.
- El historial público de git conserva su nombre/email: solo se quita de HEAD, sin reescribir.
- BD de Authelia: limpieza completa (TOTP por CLI; preferencia e identificador por SQL tras backup).

## ⚙️ Contexto técnico

- Immich: API de admin con una API key temporal (fuera del repo, nunca en el contexto): `PUT /api/admin/users/{id}/preferences` (`emailNotifications.enabled=false`) y `DELETE /api/admin/users/{id}` (`force: true`).
- SFTPGo: borrado del usuario desde la UI de admin.
- Authelia: `authelia storage user totp delete ale`; el CLI no cubre `user_preferences` ni `user_opaque_identifier`.
- Solo envían correo Immich (alta, invitación a álbum, fotos nuevas en álbum compartido) y Authelia (por acciones de la propia usuaria); SFTPGo no tiene SMTP.

## Acceptance Criteria

- [ ] #1 ale no aparece en el backend de usuarios de Authelia ni en su SealedSecret de contraseñas (desplegado con `/deploy`)
- [ ] #2 En la BD de Authelia no queda nada de `ale` (TOTP, preferencias, identificador opaco)
- [ ] #3 El usuario `Ale` está borrado de Immich sin enviarle correo, y en disco no quedan sus `library`, `upload`, `thumbs`, `encoded-video` ni `profile`
- [ ] #4 El usuario `ale` está borrado de SFTPGo
- [ ] #5 `/cold-data/sftpgo/data/ale` e `/cold-data/immich/upload/imports/ale` están borrados del host
- [ ] #6 Los snapshots `prueba-manual` nº 1 de `immich` y `sftpgo` están borrados
- [ ] #7 El fichero con la API key de Immich está borrado y la key revocada
- [ ] #8 `/cold-data/archive/ale-fotos-2026` sigue intacto

## Implementation Plan

1. PR: quitar `ALE` y `USER_ALE_PASSWORD`; actualizar la nota sobre la carpeta `ale` en la tarea de sftpgo. `synth`, `spotlessApply`, `detekt test`, golden master (diff solo en authelia). `/deploy`.
2. Immich (API): desactivar los avisos por correo de Ale y borrarla de inmediato; verificar en BD/disco.
3. SFTPGo: borrar el usuario `ale` (Dani, desde la UI).
4. Authelia: backup ad-hoc de Postgres, `totp delete`, `DELETE` de preferencia e identificador.
5. Host (con OK de Dani): `rm -rf` de las dos rutas y de los restos de Immich; `snapper delete 1` en `immich` y `sftpgo`.
6. Borrar el fichero de la key (Dani la revoca) y hacer la verificación final.

## Implementation Notes
