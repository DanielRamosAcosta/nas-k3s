---
id: NASKS-170
title: Nombrar los puertos de los Services como los del contenedor
status: Done
assignee: []
created_date: 2026-12-14 22:20
labels:
  - refactor
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

El puerto de un Service se llama como el puerto del contenedor que expone (`http`, `metrics`…), no `<contenedor>-<puerto>`. Un único helper `u.service.forWorkload(workload)` sustituye a todas las llamadas directas a `k.util.serviceFor`.

## 🎯 Contexto funcional

Sin cambio de comportamiento: los Services se actualizan en sitio, sin reinicios.

## ⚙️ Contexto técnico

- El nombre compuesto lo impone el `nameFormat` por defecto de `k.util.serviceFor` (ksonnet-util). Minecraft ya usaba `nameFormat='%(port)s'`.
- Nadie referencia los nombres compuestos: los IngressRoutes usan el número de puerto y no hay `targetPort` por nombre.
- Los Services de charts de Helm no se tocan.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Existe `u.service.forWorkload` y no quedan llamadas directas a `k.util.serviceFor`
- [x] #2 El diff de `tk export` solo cambia líneas `name:` dentro de `spec.ports` de Services
- [x] #3 Tras desplegar, los Services se actualizan sin reinicios y las apps siguen respondiendo
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Helper `lib/utils/service.libsonnet` expuesto como `u.service`, y sustituir con sed todas las llamadas `k.util.serviceFor(x)`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #495 (`0984d62`).

- 49 llamadas sustituidas (incluida Minecraft, que deja de pasar `nameFormat`).
- Diff de `tk export`: 59 líneas `name:` de `spec.ports` en 48 Services, nada más. Ningún Service queda con nombres de puerto duplicados, así que no hizo falta renombrar ningún puerto de contenedor. El único cambio a `minecraft` es el de `minecraft-router`.
- En el clúster los 48 Services tienen los nombres nuevos y ningún workload se reinició; las apps responden por Traefik.
- **Efecto no previsto**: la sync de postgres, mariadb y couchdb recreó todos sus Jobs `create-user`/`create-monitoring-user` (y el hook PostSync de wger). Con `Replace=true,Force=true`, ArgoCD reemplaza esos Jobs en cada sync de la app, cambien o no. Son idempotentes y terminaron bien, pero cualquier cambio en un Service de BD los relanza.
<!-- SECTION:NOTES:END -->
