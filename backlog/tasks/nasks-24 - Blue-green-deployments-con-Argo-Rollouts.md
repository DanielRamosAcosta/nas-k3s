---
id: NASKS-24
title: Blue-green deployments con Argo Rollouts
status: To Do
assignee: []
created_date: 2026-03-15 23:55
labels:
  - infrastructure
  - reliability
dependencies:
  - NASKS-22
  - NASKS-23
priority: low
ordinal: 0.00095367431640625
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Instalar Argo Rollouts y migrar los servicios de Deployment/StatefulSet a Rollout con estrategia blue-green.

Plan:
1. Instalar Argo Rollouts controller en el cluster (nuevo environment en Tanka).
2. Migrar servicios progresivamente de Deployment a Rollout con estrategia blue-green.
3. Configurar activeService/previewService para cada servicio.
4. Integrar con ArgoCD para que los rollouts se gestionen via GitOps.

La nueva versión se levanta en paralelo, se valida con readinessProbe, y solo entonces se hace el switch. Si no arranca, no promueve y se queda con la versión anterior.

## Qué servicios pueden convivir en dos versiones (análisis 2026-12-14)

Con el NAS casi sin tráfico, un análisis por umbrales de tráfico (canary) no tiene sentido. El blue-green sí tiene valor como **gate de tests**: el `prePromotionAnalysis` lanza tests contra el Service de preview (el pod nuevo) antes del switch.

El problema es que durante un rato conviven las dos versiones, y la mayoría de servicios no lo aguantan:

- **Migraciones al arrancar (Immich, FacturaScripts, wger…):** el pod nuevo migra el esquema de la BBDD compartida y el viejo, que sigue sirviendo, se queda contra un esquema que no entiende. Si los tests fallan y se aborta, la BBDD ya está migrada: el abort no la deshace. Para estas apps el blue-green es peor que nada. La solución de las empresas son las migraciones *expand/contract*, pero la app tiene que estar diseñada para ello, y estas no lo están.
- **SQLite / datos en hostPath (*arr, Jellyfin, slskd, Deluge…):** dos procesos sobre el mismo SQLite pueden corromperlo.
- **Instancias únicas por naturaleza:** Minecraft, crons internos de la app, Cloudflare DDNS.
- **Recursos limitados:** si la GPU (`squat.ai/dri`) solo admite una instancia, el pod nuevo no llega a arrancar mientras el viejo la ocupa.
- **StatefulSets:** Argo Rollouts solo sustituye Deployments; Postgres, MariaDB y Valkey quedan fuera de todos modos.

| Tipo de servicio | Ejemplos | Estrategia |
|---|---|---|
| Sin estado o solo con config | Traefik, Authelia\*, exporters, smtp-relay, norznab, laligaproxy | **Blue-green con tests antes de promover** |
| BBDD con migraciones | Immich, FacturaScripts, wger | **NASKS-164 (Shadow upgrade - probar la versión nueva sobre una copia de los datos)**: un blue-green sobre una *copia* de los datos |
| SQLite, hostPath o instancia única | *arr, Jellyfin, Minecraft | `Recreate` + NASKS-162 (Backup automático PreSync en apps con BBDD) + NASKS-165 (Smoke test PostSync de login OIDC) |

\* Authelia usa Postgres y también migra al arrancar, aunque en versiones menores casi nunca cambia el esquema. Para las majors, mejor shadow upgrade.

Authelia y Traefik, que es lo que más duele cuando se rompe, son buenos candidatos: con blue-green el test de login OIDC corre contra el pod nuevo **antes** de que reciba tráfico, mientras que con el smoke test PostSync corre **después**, con el auth ya roto durante un rato. El mismo test del smoke test puede servir de `prePromotionAnalysis`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Argo Rollouts controller instalado y gestionado via Tanka
- [ ] #2 Al menos un servicio migrado a Rollout con estrategia blue-green
- [ ] #3 Rollback automático funciona cuando la nueva versión no pasa healthchecks
- [ ] #4 Integrado con ArgoCD (sync/gestión via GitOps)
<!-- AC:END -->
