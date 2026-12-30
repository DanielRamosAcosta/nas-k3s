---
id: NASKS-202
title: Restringir el acceso al servidor de Minecraft con una whitelist
status: Done
assignee: []
created_date: '2026-12-30T21:10:13Z'
updated_date: '2026-12-30T21:21:05Z'
field_updated_at:
  status: '2026-12-30T21:21:05.069Z'
  content: '2026-12-30T21:21:05.069Z'
labels:
  - minecraft
  - security
dependencies: []
references:
  - >-
    https://github.com/itzg/docker-minecraft-server/blob/master/docs/configuration/server-properties.md
priority: medium
ordinal: 91000
workflow_history:
  - at: '2026-12-30T21:10:13Z'
    status: To Do
  - at: '2026-12-30T21:11:01Z'
    from: To Do
    status: In Progress
    checked: {ac: [2, 5]}
  - at: '2026-12-30T21:21:05Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 3, 4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Cerrar el servidor de Minecraft con una whitelist: solo entran los jugadores aprobados, y la lista vive cifrada en git.

## 🎯 Contexto funcional

El servidor era open-join (decisión de NASKS-82): cualquier cuenta legítima que encontrase el puerto podía entrar. Los logs muestran entradas y autenticaciones de cuentas desconocidas, así que esta tarea sustituye aquella decisión.

La lista de jugadores no se publica: el repositorio es visible y los nombres identifican a personas.

## ⚙️ Contexto técnico

- SealedSecret `minecraft-whitelist-sealed-secret` con la clave `WHITELIST`, inyectada como variable en el contenedor del servidor. Definirla ya activa `white-list` en la imagen de itzg.
- Contiene UUIDs y no nombres, para que un cambio de nick no deje a nadie fuera.
- `EXISTING_WHITELIST_FILE=SYNCHRONIZE`: git manda; lo añadido con `/whitelist add` se pierde en el siguiente arranque.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Solo pueden entrar los jugadores aprobados por el usuario
- [x] #2 La lista está cifrada en un SealedSecret y ni el código ni la tarea dicen quién está en ella
- [x] #3 La whitelist se sincroniza desde git en cada arranque: quien se quite de la lista pierde el acceso
- [x] #4 El servidor arranca bien tras el despliegue y whitelist.json contiene exactamente los UUID aprobados
- [x] #5 scripts/golden-master.sh solo muestra diferencias en la app minecraft
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Sellar la lista de UUID, inyectarla como WHITELIST en el StatefulSet con EXISTING_WHITELIST_FILE=SYNCHRONIZE, publicar y comprobar whitelist.json tras arrancar.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
CI caída: commit directo en main y manifests generados y publicados a mano, por decisión del usuario.

Desplegado y verificado: el servidor arranca con white-list=true, whitelist.json contiene exactamente los UUID aprobados y un jugador de la lista entra por la IP local. No se ha probado el rechazo con una cuenta ajena. El código llega a main por la PR #621, porque la rama está protegida. Entrar por el dominio desde la LAN falla (probable falta de hairpin NAT en el router); fuera de esta tarea.
<!-- SECTION:NOTES:END -->
