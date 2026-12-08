---
title: "Recortar los privilegios de root de sftpgo"
status: In Progress
priority: 2
labels: [sftpgo, security]
parent:
dependencies: []
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 18:50
---

## Description

## 📌 TLDR

sftpgo tiene que correr como uid 0, pero no necesita todas las capacidades de root: se limita a `CHOWN`, `DAC_OVERRIDE` y `FOWNER`, sin escalada de privilegios y con seccomp por defecto.

## 🎯 Contexto funcional

Cada usuario de SFTPGo tiene su propio uid en el host (dani 1000, alex 1001, cris 1002, ana 1003, gabriel 1004) y Samba escribe en su carpeta con `force user`. Para que lo subido por SFTPGo quede con el mismo dueño, SFTPGo hace `chown` al uid/gid del usuario, y para eso corre como root. El hallazgo B de la auditoría ("quitar el `runAsUser: 0`") era incorrecto; esto lo sustituye.

## ⚙️ Contexto técnico

- SFTPGo v2.7.6 `internal/vfs/vfs.go` `SetPathPermissions`: llama a `fs.Chown(path, uid, gid)` sin comprobar si es root → basta `CAP_CHOWN`.
- Las carpetas de usuario son `0700` de cada uid → hace falta `CAP_DAC_OVERRIDE` para entrar/escribir y `CAP_FOWNER` para chmod/chtimes de ficheros de otro dueño.
- Puertos 8080/9219 (>1024): no hace falta `NET_BIND_SERVICE`.
- No-root + capacidades no es viable en Kubernetes (sin ambient capabilities) salvo imagen propia con `setcap`.

## Acceptance Criteria

- [ ] #1 Contenedor con `capabilities: drop [ALL]`, `add [CHOWN, DAC_OVERRIDE, FOWNER]`, `allowPrivilegeEscalation: false` y seccomp `RuntimeDefault`
- [ ] #2 Las capacidades efectivas del proceso son solo esas tres
- [ ] #3 Dentro del pod se puede crear un fichero en la carpeta de otro usuario, cambiarle el dueño a su uid y ajustar permisos/fechas
- [ ] #4 SFTPGo arranca, `/healthz` y la web responden y no hay errores en Loki
- [ ] #5 Hallazgo de sftpgo corregido en el informe de auditoría

## Implementation Plan

## Implementation Notes
