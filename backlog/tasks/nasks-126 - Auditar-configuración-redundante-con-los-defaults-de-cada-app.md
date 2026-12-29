---
id: NASKS-126
title: Auditar configuración redundante con los defaults de cada app
status: Done
assignee: []
created_date: 2026-12-08 13:45
labels:
  - audit
  - config
  - refactor
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Análisis (sin cambios) de toda la configuración de `lib/**` para encontrar opciones que repiten el default de la app, que se simplificarían adaptándonos a sus defaults o que ya no tienen efecto.

## 🎯 Contexto funcional

Regla del proyecto: solo configurar lo que difiere del default. Hay configuración heredada que probablemente la incumple (p. ej. `slskd.yml` declara `directories.downloads/incomplete` cuando slskd ya usa `/app/downloads` y `/app/incomplete`).

## ⚙️ Contexto técnico

- Alcance: ficheros de config (`*.yml`, `*.json`, `*.yaml`, `*.toml`, `*.conf`, `*.xml`), env de los `.libsonnet` y sus `configMap.forEnv`, rutas de montaje, `args`/`command` y `values` de los charts Helm.
- Defaults verificados para la versión exacta de `lib/versions.json`, cada uno con su fuente.
- Categorías: A redundante, B adaptable (con riesgo), C muerta, D necesaria dudosa.
- Las rutas `/data/arr/*` y `/cold-data/*` de la biblioteca dependen de "Reorganizar el almacenamiento de data y cold-data" y se marcan como tal.
- Sin leer secretos (solo claves).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Informe en `docs/` con una tabla por servicio: opción, valor actual, default con fuente, categoría y riesgo
- [x] #2 Lista priorizada de PRs pequeñas: A, luego C, luego las B que valgan la pena
- [x] #3 Nada cambiado en `lib/**`; el informe queda sin commitear para revisión
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. 10 subagentes en paralelo por grupos (Servarr/descargadores, red y sistema, auth+comms, business+games, databases, media A, media B, monitoring, exporters, charts Helm), cada uno con defaults de la versión exacta y fuente por default; en Helm, A/C verificadas por render con/sin el valor.
2. Unir las secciones en `backlog/docs/Auditoría-de-configuración-frente-a-los-defaults.md` con resumen, problemas reales y lista priorizada de PRs.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Informe: doc-8 (Auditoría de configuración frente a los defaults) (revisado por el usuario; aplicación en NASKS-127 (Aplicar la auditoría de defaults por fases)). No se ha cambiado nada en `lib/**` ni se han leído secretos.
- Además de lo redundante, salieron 10 problemas reales (ClusterRole de kube-state-metrics, retención de Loki inactiva, claves JWT de wger, `argocdUrl` de ejemplo en ArgoCD, mautrix como root y registration duplicado, TZ de grimmory, modos debug, Promtail EOL, versiones sin fijar, biblioteca fantasma de Navidrome).
<!-- SECTION:NOTES:END -->
