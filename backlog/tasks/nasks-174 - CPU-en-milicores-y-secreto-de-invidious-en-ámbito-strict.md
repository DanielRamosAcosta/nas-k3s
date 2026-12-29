---
id: NASKS-174
title: CPU en milicores y secreto de invidious en ámbito strict
status: Done
assignee: []
created_date: 2026-12-14 23:40
labels:
  - refactor
  - secrets
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Dos retoques de convención: la CPU siempre en milicores (`cpu: '1'` de Minecraft → `'1000m'`), y los secretos en ámbito strict salvo que se usen entre namespaces (`invidious-sealed-secret` pasa de cluster-wide a strict).

## 🎯 Contexto funcional

Sin cambio de comportamiento: misma cantidad de CPU, mismos valores de secreto.

## ⚙️ Contexto técnico

- Los dos consumidores de `invidious-sealed-secret` (invidious e invidious-companion) viven en `media`.
- Se vuelve a sellar cada clave leyendo el Secret vivo y encadenándolo a `encrypt-secret.sh media invidious-sealed-secret`, sin imprimir el valor.
- `invidious-shared-sealed-secret` (contraseña de BD) sigue cluster-wide.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 La request de CPU de Minecraft es `1000m`
- [x] #2 `invidious-sealed-secret` está sellado en strict; en el export solo cambian sus dos ciphertexts y desaparece la anotación cluster-wide
- [x] #3 El controlador lo descifra con los mismos valores y invidious y el companion arrancan
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Cambiar la request en el libsonnet; volver a sellar cada clave con `kubectl get secret … | base64 -d | encrypt-secret.sh media invidious-sealed-secret` a un fichero temporal, inyectarlo con `jq --rawfile` y borrar los temporales.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #501 (`a572aba`).

- Diff de `tk export`: los dos ciphertexts, la anotación `cluster-wide` que desaparece y la línea de CPU.
- El controlador descifra el SealedSecret strict (`Synced: True`) y el hash del `data` del Secret es idéntico al de antes, así que Reloader no reinició nada; invidious y el companion siguen Running y la web responde.
- La API canonicaliza `1000m` como `1` en el StatefulSet de Minecraft; ArgoCD lo ve `Synced` (sin diff perpetuo) y no hubo reinicio (Minecraft está a 0 réplicas, lo despierta mc-router).
<!-- SECTION:NOTES:END -->
