---
title: "Defaults F11 - Biblioteca fantasma de Navidrome"
status: Done
priority: 3
labels: [navidrome]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F10 - Versiones sin fijar]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 11
---

## Description

## 📌 TLDR

Eliminar la biblioteca 1 vacía de Navidrome (apunta a `/music`).

## 🎯 Contexto funcional

Problema real 10: biblioteca fantasma sin contenido. No es config del repo: se limpia desde la interfaz (montar `/music` duplicaría todo).

## ⚙️ Contexto técnico

- Acción en la UI de Navidrome; comprobar antes que la biblioteca 1 no tiene canciones ni playlists asociadas.

## Acceptance Criteria

- [x] #1 ~~Biblioteca 1 eliminada desde la UI~~ — no aplica: Navidrome no permite borrar la biblioteca 1 (ver notas)
- [x] #2 Bibliotecas `dani` y `cris` intactas
- [x] #3 Navidrome no la recrea tras un reinicio (si la recrea, documentarlo) — documentado: `StoreMusicFolder()` la reescribe en cada arranque
- [x] #4 ~~Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue~~ — no aplica: no hubo despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

1. Comprobar en la BD (lectura) que la biblioteca 1 está vacía.
2. Borrarla desde la UI de administración con la sesión del usuario.
3. Reiniciar y comprobar que no se recrea.

## Implementation Notes

- Comprobado con `sqlite3 -readonly` (2026-12-08): biblioteca 1 "Music Library" (`/music`) con 0 canciones, 0 álbumes y 0 ficheros, sin `folder`, `library_artist`, `library_tag` ni pistas de playlist; solo tiene una fila en `user_library` (acceso de un usuario). `Dani` (id 4, 4573 canciones) y `Cris` (id 5, 861) intactas.
- **Pendiente**: no se borró. Navidrome no usa SSO (login local con contraseña) y el navegador no tenía sesión, así que no se pudo entrar a la UI sin escribir la contraseña. Hay que iniciar sesión como admin y borrar la biblioteca 1 desde Settings → Libraries (o repetir el lote con la sesión abierta).
- Ojo con el AC #3: `StoreMusicFolder()` reescribe en cada arranque la biblioteca id 1 con `MusicFolder` (`library_repository.go`, `initial_setup.go`), así que es probable que reaparezca al reiniciar. Si pasa, documentarlo y cerrar.
- **Descartada (2026-12-08).** Se intentó borrar desde la UI y Navidrome no lo permite por diseño. En v0.64.2, `persistence/library_repository.go`: `Delete` devuelve `library with ID 1 cannot be deleted`. Además, `StoreMusicFolder()` reapunta la biblioteca 1 a `ND_MUSICFOLDER` (default `/music`) en cada arranque. Montar `/music` duplicaría la música, así que la biblioteca vacía se queda. `Dani` y `Cris` siguen intactas.
- Observación: la biblioteca 1 es la única marcada como "Default for New Users". Un usuario nuevo no vería música hasta asignarle `Dani`/`Cris` a mano (o hasta marcar una de ellas como default para nuevos usuarios).
