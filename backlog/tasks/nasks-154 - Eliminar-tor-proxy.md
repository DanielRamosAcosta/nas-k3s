---
id: NASKS-154
title: Eliminar tor-proxy
status: Done
assignee: []
created_date: 2026-12-13 18:00
labels:
  - arr
  - cleanup
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Quitar tor-proxy del repo y del clúster: norznab ya no lo usa desde #472 y ningún otro servicio lo referencia.

## 🎯 Contexto funcional

- norznab salía por Tor para llegar a DonTorrent; desde #472 enruta por laliga-proxy, así que tor-proxy corre sin clientes.

## ⚙️ Contexto técnico

- Ficheros: `lib/arr/tor-proxy/`, su entrada en `environments/arr/main.jsonnet` y `torProxy` en `lib/versions.json`.
- La Application `tor-proxy` tiene el finalizer de cascada, así que al desaparecer del render Argo CD borra su Deployment, Service y ConfigMap.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 No queda ninguna referencia a tor-proxy en el código (lib/, environments/, scripts/, CI)
- [x] #2 La Application y los recursos de tor-proxy desaparecen del clúster
- [x] #3 norznab sigue respondiendo
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #474 (`7a1f5a7`).

- Antes de borrar, un grep sobre `lib/`, `environments/`, `scripts/`, `.github/` y la config de Renovate solo encontró el módulo, su entrada en el entorno `arr` y `torProxy` en `versions.json`. En el clúster, ningún Deployment, StatefulSet ni ConfigMap apuntaba a `tor-proxy`. Las menciones en tareas y auditorías antiguas se quedan como historial.
- Argo CD podó la Application `tor-proxy` y el finalizer de cascada borró su Deployment, el Service `tor-proxy` y el ConfigMap `torrc`.
- norznab sigue respondiendo a `t=caps`.
<!-- SECTION:NOTES:END -->
