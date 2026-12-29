---
id: NASKS-144
title: Recortar los privilegios de root de sftpgo
status: Done
assignee: []
created_date: 2026-12-08 18:50
labels:
  - sftpgo
  - security
dependencies: []
references:
  - doc-8
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

sftpgo tiene que correr como uid 0, pero no necesita todas las capacidades de root: se limita a `CHOWN`, `DAC_OVERRIDE` y `FOWNER`, sin escalada de privilegios y con seccomp por defecto.

## 🎯 Contexto funcional

Cada usuario de SFTPGo tiene su propio uid en el host (dani 1000, alex 1001, cris 1002, ana 1003, gabriel 1004) y Samba escribe en su carpeta con `force user`. Para que lo subido por SFTPGo quede con el mismo dueño, SFTPGo hace `chown` al uid/gid del usuario, y para eso corre como root. El hallazgo B de la auditoría ("quitar el `runAsUser: 0`") era incorrecto; esto lo sustituye.

## ⚙️ Contexto técnico

- SFTPGo v2.7.6 `internal/vfs/vfs.go` `SetPathPermissions`: llama a `fs.Chown(path, uid, gid)` sin comprobar si es root → basta `CAP_CHOWN`.
- Las carpetas de usuario son `0700` de cada uid → hace falta `CAP_DAC_OVERRIDE` para entrar/escribir y `CAP_FOWNER` para chmod/chtimes de ficheros de otro dueño.
- Puertos 8080/9219 (>1024): no hace falta `NET_BIND_SERVICE`.
- No-root + capacidades no es viable en Kubernetes (sin ambient capabilities) salvo imagen propia con `setcap`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Contenedor con `capabilities: drop [ALL]`, `add [CHOWN, DAC_OVERRIDE, FOWNER]`, `allowPrivilegeEscalation: false` y seccomp `RuntimeDefault`
- [x] #2 Las capacidades efectivas del proceso son solo esas tres
- [x] #3 Dentro del pod se puede crear un fichero en la carpeta de otro usuario, cambiarle el dueño a su uid y ajustar permisos/fechas
- [x] #4 SFTPGo arranca, `/healthz` y la web responden y no hay errores en Loki
- [x] #5 Hallazgo de sftpgo corregido en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Revisar el `securityContext` actual (root con todas las capacidades por defecto), puertos (8080/9219) y permisos de las carpetas (`0700` por usuario).
2. Añadir al contenedor `drop [ALL]` + `add [CHOWN, DAC_OVERRIDE, FOWNER]`, `allowPrivilegeEscalation: false` y seccomp `RuntimeDefault`, con un comentario del porqué del root.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- #441 (`97cd7dd`).
- Dentro del pod: `CapEff`/`CapPrm`/`CapBnd` = `0xb` (bits 0 CHOWN, 1 DAC_OVERRIDE, 3 FOWNER), `NoNewPrivs: 1`, `Seccomp: 2`. `mknod` devuelve `Operation not permitted` (antes, como root completo, se podía).
- Prueba en `/srv/sftpgo/alex` (`0700`, uid 1001): crear fichero, `chown 1001:100`, `chmod 600`, cambiar fechas y borrar → todo OK; el fichero de prueba se borró.
- `/healthz` ok; `/web/client/login` y `/web/admin/login` en `cloud.danielramos.me` dan 200; sin errores en Loki.
- SFTPGo avisa al arrancar de que corre con uid efectivo 0 y recomienda una cuenta sin privilegios. El aviso ya existía y seguirá: depende solo del uid. Es el precio de usar `uid`/`gid` por usuario; con las capacidades recortadas, ese root solo puede gestionar dueños y permisos de ficheros.
- Carpeta `/cold-data/sftpgo/data/ale` (dani, `0777`) sin share de Samba: parece un resto; no se ha tocado. Se borra en NASKS-179 (Dar de baja a ale del NAS).
<!-- SECTION:NOTES:END -->
