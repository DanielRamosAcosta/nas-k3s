---
title: "Defaults F11 - Biblioteca fantasma de Navidrome"
status: In Progress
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

- [ ] #1 Biblioteca 1 eliminada desde la UI
- [ ] #2 Bibliotecas `dani` y `cris` intactas
- [ ] #3 Navidrome no la recrea tras un reinicio (si la recrea, documentarlo)
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

1. Comprobar en la BD (lectura) que la biblioteca 1 está vacía.
2. Borrarla desde la UI de administración con la sesión del usuario.
3. Reiniciar y comprobar que no se recrea.

## Implementation Notes

- Comprobado con `sqlite3 -readonly` (2026-12-08): biblioteca 1 "Music Library" (`/music`) con 0 canciones, 0 álbumes y 0 ficheros, sin `folder`, `library_artist`, `library_tag` ni pistas de playlist; solo tiene una fila en `user_library` (acceso de un usuario). `Dani` (id 4, 4573 canciones) y `Cris` (id 5, 861) intactas.
- **Pendiente**: no se borró. Navidrome no usa SSO (login local con contraseña) y el navegador no tenía sesión, así que no se pudo entrar a la UI sin escribir la contraseña. Hay que iniciar sesión como admin y borrar la biblioteca 1 desde Settings → Libraries (o repetir el lote con la sesión abierta).
- Ojo con el AC #3: `StoreMusicFolder()` reescribe en cada arranque la biblioteca id 1 con `MusicFolder` (`library_repository.go`, `initial_setup.go`), así que es probable que reaparezca al reiniciar. Si pasa, documentarlo y cerrar.
