---
id: NASKS-169
title: Ordenar alfabéticamente los clientes OIDC de Authelia
status: Done
assignee: []
created_date: 2026-12-14 21:40
labels:
  - auth
dependencies: []
references:
  - NASKS-155
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Ordenar `identity_providers.oidc.clients` de `authelia.config.yml` por `client_name` en orden de bytes (mayúsculas antes que minúsculas), sin tocar el contenido de ningún cliente.

## 🎯 Contexto funcional

Sin cambio de comportamiento; Authelia se reinicia una vez vía Reloader.

## ⚙️ Contexto técnico

Orden resultante: ArgoCD, ArgoCD CLI, FacturaScripts, Grafana, Grimmory, Immich, Jellyfin, SFTPGo, Seerr, Synapse, wger.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Los clientes quedan en el orden de bytes de `client_name`
- [x] #2 El diff de `tk export` solo muestra bloques movidos dentro del ConfigMap de `configuration.yml`
- [x] #3 Authelia arranca bien tras el reinicio
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Reordenar los bloques por `client_name.encode()` dejando los separadores (líneas en blanco) en su posición original.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #491 (`f58b5f2`).

- Verificado: los 11 bloques no cambian (mismo hash del conjunto) y la cabecera hasta `clients:` es idéntica. En `tk export` solo cambia `ConfigMap-configuration-yml` (misma metadata, `data` igual al fichero).
- Authelia se reinició una vez vía Reloader y registró "Startup complete".
<!-- SECTION:NOTES:END -->
