---
id: NASKS-173
title: Derivar el tipo de los hostPath de la ruta
status: Done
assignee: []
created_date: 2026-12-14 23:20
labels:
  - refactor
  - storage
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

El tipo de un hostPath lo decide la ruta: `/data/…` es `DirectoryOrCreate` (estado de la app, se crea en el primer despliegue) y `/cold-data/…` es `Directory` (debe existir, nunca se crea por accidente). `u.volume.fromHostPath(name, path, type=null)` lo deriva; las excepciones (ficheros, dispositivos, rutas del sistema) lo pasan explícito.

## 🎯 Contexto funcional

Un `/cold-data` que falte deja el pod sin arrancar en vez de crear un directorio vacío en el disco equivocado. Los pods afectados se reinician una vez.

## ⚙️ Contexto técnico

- Todos los hostPath propios pasan por el helper (antes 17 por `u.volume`, 44 directos a k sin tipo y 12 con `withType` a mano).
- Excepciones explícitas: `/`, `/proc`, `/sys`, `/dev`, `/run/udev`, `/var/lib/kubelet/device-plugins` (`Directory`) y `/etc/machine-id` (`File`).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Todos los hostPath propios pasan por `u.volume.fromHostPath` y no queda `hostPath.withType` a mano
- [x] #2 Todas las rutas de `/cold-data` existen en el NAS antes de fusionar
- [x] #3 El diff de `tk export` solo añade o cambia líneas `type:` de hostPath
- [x] #4 Los pods afectados arrancan tras el despliegue
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Helper con `type=null` que deriva del prefijo; pasar todas las llamadas (`volume.fromHostPath` de k incluidas) por `u.volume.fromHostPath`, quitando el `withType` cuando coincide con la regla.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #499 (`d64a8ce`).

- Se migraron también las 44 llamadas directas a k sin tipo, no solo las 12 con `withType`: si no, la regla no cubría todos los hostPath.
- Jellyfin `/cold-data/media` pasa de `DirectoryOrCreate` a `Directory` (por la regla, no se dejó como excepción).
- Antes de fusionar: las 16 rutas de `/cold-data` existen en el NAS.
- Diff de `tk export`: 49 `type:` añadidos y 1 cambiado; los 64 hostPath cumplen la regla. Traefik (values de Helm) ya tenía `/data/traefik` con `DirectoryOrCreate`.
- En el clúster: todos los workloads completaron el rollout, sin `FailedMount`, y las apps responden.
<!-- SECTION:NOTES:END -->
