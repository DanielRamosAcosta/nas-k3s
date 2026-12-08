---
title: "Defaults F11 - Biblioteca fantasma de Navidrome"
status: To Do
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

## Implementation Notes
