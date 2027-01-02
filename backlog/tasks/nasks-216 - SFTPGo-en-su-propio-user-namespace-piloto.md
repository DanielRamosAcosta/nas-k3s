---
id: NASKS-216
title: SFTPGo en su propio user namespace (piloto)
status: Done
assignee: []
created_date: '2027-01-02T11:44:34Z'
updated_date: '2027-01-02T12:46:39Z'
field_updated_at:
  status: '2027-01-02T12:46:39.608Z'
  content: '2027-01-02T12:46:24.728Z'
labels:
  - security
  - sftpgo
dependencies: []
references:
  - https://kubernetes.io/docs/concepts/workloads/pods/user-namespaces/
  - NASKS-144
  - NASKS-206
priority: medium
ordinal: 105000
workflow_history:
  - at: '2027-01-02T11:44:34Z'
    status: To Do
  - at: '2027-01-02T11:44:35Z'
    from: To Do
    status: In Progress
  - at: '2027-01-02T11:56:06Z'
    checked: {ac: [1, 2]}
  - at: '2027-01-02T12:15:41Z'
    checked: {ac: [3]}
  - at: '2027-01-02T12:46:39Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

SFTPGo corre como root y está publicado en internet. Con `hostUsers: false`, ese root deja de ser root en el NAS si alguien se escapa del contenedor. Es el piloto antes de extenderlo a todos los pods.

## 🎯 Contexto funcional

- SFTPGo necesita ser root (NASKS-144): cada carpeta es `0700` de su persona, Samba escribe con `force user` y SFTPGo hace `chown` para que lo subido conserve el mismo dueño.
- No cambia nada para los usuarios, ni para Samba, ni para la sincronización con Google Drive.
- No protege los ficheros de un SFTPGo comprometido, que seguirá viendo las carpetas de todos.

## ⚙️ Contexto técnico

- Los volúmenes se montan con idmap: en disco se conservan los uids reales. Las carpetas son uids 1000-1005 y gid 100, dentro del rango de 65536 de cada pod.
- Comprobado en el clúster: `UserNamespacesSupport` activo (beta en 1.35), runc con `userNamespaces: true` y btrfs, que admite idmap. CrowdSec ya corre así (NASKS-206).
- Descartado: un uid propio con un grupo por persona y carpetas `2770`. Obliga a cambiar los permisos de todos los ficheros, Samba y la sincronización, mezcla dueños, y SFTPGo seguiría viendo todo.
- Vuelta atrás: revertir el commit. No hay datos que migrar.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El DSL permite que un pod corra en su propio user namespace, y solo SFTPGo lo usa (golden master sin más diferencias)
- [x] #2 El root de SFTPGo es un uid sin privilegios en el NAS
- [x] #3 Lo subido, sobrescrito, renombrado y borrado por la web conserva el dueño de cada persona y se puede editar por Samba, y al revés
- [ ] #4 Sin errores de permisos en Loki unas horas después
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `OwnUserNamespace()` en `PodScope`, que emite `hostUsers: false`.
2. Usarlo en SFTPGo; golden master: solo cambia sftpgo.
3. Desplegar y comprobar el uid_map, los dueños desde el pod y desde el NAS, y los logs.
4. Prueba real por la web y por Samba, en los dos sentidos.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- #705 (`42b6a154`), desplegado el 2027-01-02.
- `uid_map` del pod: 0 -> 1835663360, 65536 uids. En el NAS, el proceso corre con ese uid.
- Los dueños de las carpetas se ven igual desde el pod y desde el NAS. Fichero de prueba creado como root en el pod con chown, chmod y cambio de fecha: mismo dueño, permisos y fecha en el NAS, editable por su dueño, y borrado después.
- `/web/client/login` da 200. En Loki solo sale el aviso de siempre sobre el uid 0.
- Falta: prueba real por la web y por Samba, y revisar Loki unas horas después.

- Prueba real del usuario por la web y por Samba, correcta. En Loki constan la subida y el borrado por la web; sobrescribir y renombrar desde el pod un fichero creado en el NAS por su dueño, comprobado aparte. Dueño y permisos correctos en todos los casos.

- Cerrada por decisión del usuario el 2027-01-02, con los criterios sin marcar pendientes de comprobar con el uso.
<!-- SECTION:NOTES:END -->
