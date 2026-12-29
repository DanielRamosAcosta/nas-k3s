---
id: NASKS-101
title: Construir Main v2 dashboard monolitico con pestanas
status: In Progress
assignee: []
created_date: '2026-10-16T22:33:00Z'
updated_date: '2026-12-29T23:28:49Z'
field_updated_at:
  content: '2026-12-29T23:28:49.470Z'
labels:
  - monitoring
  - observability
  - grafana
  - dashboards
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Rehacer el dashboard "Main" como un monolito navegable por **pestañas** (schema v2 `TabsLayout` de Grafana, inspirado en el dashboard interno de Inditex), reorganizado en 10 pestañas por dominio funcional y aprovechando las métricas nuevas (exporters de BD, blackbox, loki/promtail/grafana/VM). Absorbe los dashboards de prueba (arr-stuff, immich); Vanity se queda aparte.

## 🎯 Contexto funcional

El Main actual (v1, 72 paneles en 7 filas) está desequilibrado: mucha capa física, poca de datos/aplicación. Con la feature de pestañas de Grafana el monolito pasa a ser cómodo. Objetivo: una sola pantalla "¿está todo bien?" (Overview) + pestañas de detalle por dominio.

## ⚙️ Contexto técnico

- Dashboard nuevo (no se pisa el Main actual hasta validar). Datasource VictoriaMetrics `{type: victoriametrics-metrics-datasource, uid: P4169E866C3094E38}`.
- Construcción vía MCP `grafanaSelfHosted` (`update_dashboard`). Verificación visual con claude-in-chrome navegando cada pestaña.
- Métricas verificadas vivas en VM para todas las pestañas (host, storage, UPS `network_ups_tools_*`, k8s kube-state, traefik, BD `pg_/mysql_/redis_/couchdb_`, blackbox `probe_*`, observabilidad `loki_/vm_/grafana_`, apps `scraparr_/immich_statistics_/jellyfin_/deluge_/cs_/synapse_/django_`).

### Pestañas (Apps todo junto, por decisión del usuario)

1. Overview · 2. Host · 3. Storage · 4. Power (UPS) · 5. Kubernetes · 6. Network & Ingress · 7. Databases · 8. Observability · 9. Security & Auth · 10. Apps
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Dashboard "Main v2" creado con las 10 pestañas y paneles con queries que devuelven datos (sin "No data"/"datasource not found")
- [ ] #2 Verificado visualmente en navegador: las 10 pestañas renderizan y se ven bien
- [ ] #3 Apps en una sola pestaña con sub-filas por app (arr, immich, playback, deluge, synapse, wger, minecraft, email)
- [ ] #4 Refresh ajustado (30s salvo Overview) y rango por defecto sensato
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Verificar métricas vivas en VM para las 10 pestañas.
2. Estudiar formato schema v2 (`TabsLayout`) del JSON de Inditex.
3. Generar el dashboard con script Python (`/tmp/gen_main_v2.py`): cada panel individual → ensamblado en `elements` + `layout` TabsLayout.
4. Crear vía MCP `update_dashboard` (uid `nasmainv2`).
5. Verificar pestaña a pestaña con claude-in-chrome.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **Dashboard creado**: uid `nasmainv2` → https://grafana.danielramos.me/d/nasmainv2 — 40 paneles, 10 pestañas.
- **Enfoque**: generador Python que crea cada panel y los ensambla; evita escribir 40 paneles a mano. El schema v2 `TabsLayout` (tabs → RowsLayout → GridLayout) es lo que da pestañas de verdad (v1 solo da filas colapsables).
- **Verificado en navegador** (datos reales): Overview (semáforos + alertlist), Databases (pg_up/mysql_up/redis_up=1, tamaño por BD), Apps (sub-filas arr/immich+playback/matrix), Kubernetes (pods, reinicios, frescura backups).
- **Limitación MCP**: el token solo puede **crear** dashboards v2 (POST k8s api); GET/PUT/DELETE dan 403. No se puede overwrite → cada iteración necesita uid nuevo. kubectl no vale (los dashboards son aggregated API de Grafana, no CRD en k3s).

### V2 DEFINITIVO (preserva todo): `nasmainv5`
- https://grafana.danielramos.me/d/nasmainv5 — **65 paneles originales de Main preservados verbatim** + **51 nuevos** = 116 elementos, 10 pestañas, variable `start_metrics` incluida.
- Enfoque final: script `/tmp/build_main_v2.py` hace GET del Main original (da4564c) → convierte cada panel v1→v2 **copiando datasource/targets/fieldConfig/options tal cual** → reubica en pestañas (rows originales → tabs: System→Host, SSDs+HDDs→Storage, UPS→Power, Cluster Health→Kubernetes, Requests→Network; + Overview/Databases/Observability/Security/Apps nuevos) → POST por la k8s API con `$GRAFANA_SELF_HOSTED_TOKEN` (mismo token del MCP; lee de env var, nunca se imprime).
- **Claves aprendidas**:
  - El token puede **crear** v2 (POST k8s api) pero no GET/PUT/DELETE de v2 (403). GET del Main original va por la API clásica (`/api/dashboards/uid`).
  - **apiVersion CRÍTICA**: postear a `v2alpha1` da "Plugin VizConfig not found" en todos los paneles. Hay que usar **`v2beta1`** (preferida del server: `v2`). Mismo JSON, solo cambia la apiVersion del objeto k8s y del endpoint.
  - `pluginVersion` de los paneles: forzar `13.1.5` (el `13.0.2` original no resuelve en esta instancia).
- Verificado en navegador (datos reales): Host (temperaturas/CPU multi-core/RAM/Load), Storage (heatmap IOPS, SMART status, lifetime, fans), Databases (exporters nuevos), etc.

### Pendiente (no bloqueante)
- Bargauge "Antigüedad backup PG por BD": `legendFormat` provisional (la métrica `pg_backup_last_backup_epoch` no tiene label `datname`) → ajustar al label real.
- Panel original "Storage" (bargauge en Host) sale vacío — comprobar su query (idéntica al Main original).
- **Dashboards de prueba huérfanos a borrar a mano** (token sin permiso delete): `main-v2`, `mainv2`, `nasmainv2`, `nasmainv3`, `nasmainv4`.
- Decidir uid/nombre definitivo (ahora `nasmainv5`) y si reemplaza al Main actual.
<!-- SECTION:NOTES:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @claude
created: 2026-12-29T23:28:49Z

---

Se archiva: el dashboard Main v2 (nasmainv5) ya no existe en Grafana. El 2026-12-29 solo quedan Main, Immich, Arr-stuff y NAS Vanity.

---
<!-- COMMENTS:END -->
