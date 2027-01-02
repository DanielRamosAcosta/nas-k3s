---
id: NASKS-216
title: SFTPGo en su propio user namespace (piloto)
status: In Progress
assignee: []
created_date: '2027-01-02T11:44:34Z'
updated_date: '2027-01-02T11:44:35Z'
field_updated_at:
  status: '2027-01-02T11:44:35.332Z'
  content: '2027-01-02T11:44:35.332Z'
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
- [ ] #1 El DSL permite que un pod corra en su propio user namespace, y solo SFTPGo lo usa (golden master sin más diferencias)
- [ ] #2 El root de SFTPGo es un uid sin privilegios en el NAS
- [ ] #3 Lo subido, sobrescrito, renombrado y borrado por la web conserva el dueño de cada persona y se puede editar por Samba, y al revés
- [ ] #4 Sin errores de permisos en Loki unas horas después
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `OwnUserNamespace()` en `PodScope`, que emite `hostUsers: false`.
2. Usarlo en SFTPGo; golden master: solo cambia sftpgo.
3. Desplegar y comprobar el uid_map, los dueños desde el pod y desde el NAS, y los logs.
4. Prueba real por la web y por Samba, en los dos sentidos.
<!-- SECTION:PLAN:END -->
