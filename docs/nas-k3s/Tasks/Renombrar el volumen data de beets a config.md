---
title: "Renombrar el volumen data de beets a config"
status: Done
priority: 3
labels:
  - media
  - cleanup
parent:
references: []
created_date: 2026-12-13 18:45
---

## Description

## 📌 TLDR

Renombrar el volumen hostPath `data` de beets (`/data/beets/data`, montado en `/config`) a `config`, en el volumen y en el volumeMount. La ruta del host no cambia.

## 🎯 Contexto funcional

- Solo legibilidad: el nombre del volumen pasa a coincidir con su punto de montaje.

## ⚙️ Contexto técnico

- `lib/media/beets/beets.libsonnet`: `u.volume.fromHostPath` y `volumeMount.new`.
- Cambia el pod template, así que beets se reinicia una vez; los datos siguen en el mismo directorio del host.

## Acceptance Criteria

- [x] #1 El volumen y su montaje se llaman `config` y apuntan a la misma ruta del host
- [x] #2 beets arranca sano y conserva su biblioteca

## Implementation Plan

## Implementation Notes

PR #477 (`98f1977`).

- El diff del `tk export` solo cambia el nombre del volumen y de su montaje; el ConfigMap montado en `/config/config.yaml` se llama `config-yaml`, así que no choca.
- beets se reinició una vez: la Application está `Synced`/`Healthy`, `/config` tiene `library.db` y el resto de ficheros, y `beet stats` da 4173 pistas.
