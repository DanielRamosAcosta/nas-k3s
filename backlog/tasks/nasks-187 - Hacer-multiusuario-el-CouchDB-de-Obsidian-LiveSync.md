---
id: NASKS-187
title: Hacer multiusuario el CouchDB de Obsidian LiveSync
status: In Progress
assignee: []
created_date: '2026-12-21T12:33:00Z'
updated_date: '2026-12-31T16:15:33Z'
field_updated_at:
  content: '2026-12-31T16:15:33.433Z'
labels:
  - couchdb
  - obsidian
dependencies: []
priority: medium
workflow_history:
  - at: '2026-12-31T16:10:27Z'
    checked: {ac: [8]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Pasar del único usuario `obsidian` con la BBDD `obsidian-vault` a un modelo de usuarios (`dani`, `cris`) y vaults con su lista de miembros: `vault-dani`, `vault-cris` y el compartido `vault-cris-dani`.

## 🎯 Contexto funcional

Hoy CouchDB sirve un solo vault (el personal de Dani) con un solo usuario. Queremos que Cris tenga su propio vault, más uno compartido entre los dos, cada persona con sus credenciales y sin acceso a los vaults de los que no es miembro. Añadir usuarios o vaults en el futuro debe ser trivial.

## ⚙️ Contexto técnico

**Modelo** (`namespaces/databases/couchdb/CouchDb.kt`). Hoy `CouchDbUser` liga un usuario a una sola BBDD. Se separa en:

```kotlin
enum class CouchDbUser(sealedPassword) { DANI, CRIS }

enum class CouchDbVault(vararg members: CouchDbUser) {
  DANI(CouchDbUser.DANI),               // vault-dani
  CRIS(CouchDbUser.CRIS),               // vault-cris
  SHARED(CouchDbUser.CRIS, CouchDbUser.DANI), // vault-cris-dani
}
```

- El nombre de la BBDD se **deriva de los miembros**: `vault-<miembro>-<miembro>…`. Decisión consciente: no se espera cambiar los miembros de un vault ni tener más de un vault por grupo de personas. Si los miembros cambiaran, el nombre cambiaría y habría que migrar (CouchDB no renombra BBDD): BBDD nueva + «Rebuild remote» en todos los dispositivos.
- La pertenencia vive en el `_security` de cada BBDD (`names` como members y admins; LiveSync necesita ser admin de su BBDD para crear design docs), no en roles del usuario: con roles, cambiar la pertenencia obligaría a reescribir el doc del usuario, y el Job de usuarios no toca un usuario existente (409).

**Jobs**: `create-user.sh` pasa a ser `provision.sh`: comparte la espera a `/_up` y los helpers HTTP, y ejecuta los pasos según las variables que recibe (un solo script en vez de dos copias de esos helpers).
- Con `USER_NAME` + `USER_PASSWORD` — crea el usuario en `_users` (409 = ya existe). Un Job `create-user-<usuario>` por `CouchDbUser`, con su contraseña sellada.
- Con `DB_NAME` + `MEMBERS` (array JSON generado en Kotlin) — crea la BBDD (412 = ya existe) y sobrescribe su `_security` con los miembros. Un Job `create-vault-<miembros>` por `CouchDbVault`; solo necesita el admin.

**Operación (fuera de git)**:
- Contraseñas de `dani` y `cris`: Claude las genera directamente a fichero, sin mostrarlas nunca, fuera del repo y legibles solo por el usuario:
  ```bash
  mkdir -p -m 700 ~/.secrets/couchdb
  for u in dani cris; do
    (umask 077; openssl rand -base64 33 | tr -d '\n' > ~/.secrets/couchdb/$u)  # 44 caracteres, sin '=' ni salto de línea
  done
  ```
  Se sellan canalizando el fichero al script (`./scripts/encrypt-secret.sh <namespace> <nombre-del-sealed-secret>` con el nombre del SealedSecret de cada Job) y el texto cifrado va a `CouchDbUser`. Dani guarda las dos en su gestor de contraseñas y le pasa la suya a Cris por un canal seguro. Después se borran los ficheros (`rm -f ~/.secrets/couchdb/{dani,cris}`); no se quedan en disco indefinidamente. Como son largas, en los dispositivos se meten con la setup URI o el QR, no tecleándolas.
- Migración del vault personal: apuntar LiveSync a `vault-dani` con el usuario `dani` y hacer «Rebuild remote» desde un dispositivo con el vault completo; luego reconfigurar el resto de dispositivos.
- Si se usa E2E en el vault compartido, ambos deben usar la misma passphrase.
- Los Jobs nunca borran: `obsidian` y `obsidian-vault` hay que borrarlos a mano en CouchDB tras verificar.

**Migración en los clientes (a mano, no por el CLI de Obsidian)**

El CLI de Obsidian llega al vault `knowledge` y al plugin (`obsidian command id=obsidian-livesync:…`, `obsidian eval`), pero la migración se hace desde la UI del plugin:
- «Rebuild remote» no es un comando expuesto (está en *Maintenance*); lanzarlo vía `eval` sobre internals del plugin es frágil, y es la operación que sobrescribe el remoto.
- La contraseña de `dani` no puede pasar por el contexto de Claude, y los settings del plugin (`.obsidian/plugins/obsidian-livesync/data.json`) contienen contraseña y passphrase E2E: no se leen ni se vuelcan.
- El móvil no es alcanzable por el CLI.

Pasos:
1. **Escritorio (dispositivo con el vault completo)**: en los ajustes de LiveSync cambiar la BBDD a `vault-dani`, el usuario a `dani` y su contraseña (desde el gestor de contraseñas) → *Maintenance* → «Rebuild remote». Opcional: Claude puede cambiar solo `couchDB_DBNAME`/`couchDB_USER` (no secretos) con `obsidian eval`; contraseña y rebuild siempre a mano.
2. **Verificación**: Claude comprueba que `vault-dani` tiene documentos (recuento por curl con el admin desde el clúster, sin leer secretos del plugin).
3. **Móvil y resto de dispositivos**: generar una *setup URI* o QR con la config nueva (`livesync-copysetupuri` / `livesync-setting-qr`) y aplicarla en cada dispositivo, en lugar de reteclear todo.
4. **Cris**: lo mismo con su usuario para `vault-cris` (empieza vacío) y `vault-cris-dani`; en el compartido, uno de los dos crea el contenido inicial y el otro se une.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Existen los usuarios `dani` y `cris`, con contraseñas selladas en git y en claro solo en el gestor de contraseñas.
- [x] #2 Cada vault es una entrada de `CouchDbVault` con su lista de miembros y genera la BBDD `vault-<miembros>` (`vault-dani`, `vault-cris`, `vault-cris-dani`), cuyo `_security` fija un Job idempotente.
- [x] #3 Añadir un usuario o un vault solo exige una entrada en el enum correspondiente.
- [x] #4 Un usuario no puede acceder a un vault del que no es miembro (comprobado con curl: 403).
- [ ] #5 El vault personal de Dani está migrado a `vault-dani` vía «Rebuild remote» y sincroniza en escritorio y móvil.
- [ ] #6 Cris tiene configurados su vault personal y el compartido, y sincronizan.
- [ ] #7 El vault compartido sincroniza entre ambos (con passphrase E2E común si se usa).
- [x] #8 Tras verificar, el usuario `obsidian` y la BBDD `obsidian-vault` están borrados de CouchDB y fuera del código.
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
👤 = interviene Dani.

1. **Arranque** — tarea en In Progress; contraseñas generadas en `~/.secrets/couchdb/{dani,cris}` sin mostrarlas. 👤 Guardarlas en el gestor de contraseñas.
2. **Código** — sellar las contraseñas desde los ficheros; separar `CouchDbUser`/`CouchDbVault`; partir el script en un único `provision.sh` con dos pasos opcionales (Job `create-user-<usuario>` con `USER_NAME`, Job `create-vault-<miembros>` con `DB_NAME` + `MEMBERS` como array JSON); quitar `OBSIDIAN` del código ya (los Jobs no borran, así que `obsidian`/`obsidian-vault` siguen vivos en CouchDB y el vault sigue sincronizando mientras se migra). `synth`, `spotless`, `detekt test`, `golden-master.sh` (diff solo en `couchdb`).
3. **Despliegue** — 👤 revisar el diff → `/deploy` (PR, CI, merge, ArgoCD). Verificar en Loki que los Jobs terminan bien; curl: existen los usuarios y las BBDD, y `cris` recibe 403 en `vault-dani` (#4).
4. **Vault `knowledge`** — 👤 en escritorio: BBDD `vault-dani`, usuario `dani`, contraseña → «Rebuild remote». Claude verifica el recuento de docs en `vault-dani`. 👤 Resto de dispositivos con setup URI/QR.
5. **Cris y compartido** — 👤 pasar la contraseña a Cris por un canal seguro; configurar `vault-cris` y `vault-cris-dani`; uno crea el compartido y el otro se une (passphrase E2E común); probar un cambio en ambos sentidos.
6. **Limpieza** — 👤 confirmar que todo sincroniza → Claude borra `obsidian` y `obsidian-vault` con curl (pidiendo confirmación antes, es irreversible) y los ficheros de `~/.secrets/couchdb/` (tras confirmar que están en el gestor).
7. **Cierre** — repasar los AC, Implementation Notes, 👤 OK → `status: Done` y commit.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Limpieza hecha el 31-12-2026, a petición de Dani: borrados de CouchDB la BBDD `obsidian-vault` (2,5 GB) y el usuario `obsidian`; ya no estaban en el código. Antes se compararon nombres, fechas y tamaños con los vaults nuevos, y se comprobó que los 17 adjuntos que solo estaban en la antigua se conservan fuera de CouchDB.

Pendiente: `obsidian-vault` recibió su última escritura el 27-12, después de crear `vault-dani`, así que puede quedar un dispositivo por reconfigurar. `vault-cris` sigue sin documentos.
<!-- SECTION:NOTES:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @claude
created: 2026-12-29T23:28:49Z

---

Revisión del 2026-12-29: casi lista. El código ya solo declara los usuarios `dani` y `cris` y los vaults `vault-dani`, `vault-cris` y `vault-cris-dani`.

Falta: confirmar que sincronizan el vault de Dani (escritorio y móvil), el de Cris y el compartido, y que el usuario `obsidian` y la BBDD `obsidian-vault` están borrados dentro de CouchDB.

---
<!-- COMMENTS:END -->
