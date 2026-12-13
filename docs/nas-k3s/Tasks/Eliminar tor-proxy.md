---
title: "Eliminar tor-proxy"
status: In Progress
priority: 3
labels:
  - arr
  - cleanup
parent:
references: []
created_date: 2026-12-13 18:00
---

## Description

## 📌 TLDR

Quitar tor-proxy del repo y del clúster: norznab ya no lo usa desde #472 y ningún otro servicio lo referencia.

## 🎯 Contexto funcional

- norznab salía por Tor para llegar a DonTorrent; desde #472 enruta por laliga-proxy, así que tor-proxy corre sin clientes.

## ⚙️ Contexto técnico

- Ficheros: `lib/arr/tor-proxy/`, su entrada en `environments/arr/main.jsonnet` y `torProxy` en `lib/versions.json`.
- La Application `tor-proxy` tiene el finalizer de cascada, así que al desaparecer del render Argo CD borra su Deployment, Service y ConfigMap.

## Acceptance Criteria

- [ ] #1 No queda ninguna referencia a tor-proxy en el código (lib/, environments/, scripts/, CI)
- [ ] #2 La Application y los recursos de tor-proxy desaparecen del clúster
- [ ] #3 norznab sigue respondiendo

## Implementation Plan

## Implementation Notes
