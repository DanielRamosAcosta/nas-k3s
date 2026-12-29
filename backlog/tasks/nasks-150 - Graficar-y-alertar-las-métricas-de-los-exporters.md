---
id: NASKS-150
title: Graficar y alertar las métricas de los exporters
status: To Do
assignee: []
created_date: 2026-12-13 13:00
labels:
  - monitoring
dependencies: []
references:
  - doc-9
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Varios exporters se scrapean pero ningún panel ni alerta usa sus métricas. Se mantienen todos (sirven para depurar), pero hay que darles uso: paneles para lo útil, alertas para lo crítico, y arreglar los que hoy solo generan ruido.

## 🎯 Contexto funcional

Revisado el 2026-12-13 contra las consultas de los 4 dashboards (Main, Immich, Vanity, Arr-stuff) y las 11 alertas de Grafana. Decisión: no quitar ningún exporter. El dashboard Vanity solo usa `cs_active_decisions` de crowdsec de esta lista; comprobar si debería incluir más.

## ⚙️ Contexto técnico

Targets sin consumidor, con la propuesta de uso:

1. **postgres-exporter** (`pg_*`, ~1.2k series): alerta `pg_up == 0` y de conexiones o tamaño de BD; es la BBDD compartida.
2. **blackbox-http** (radarr, whisparr, google): alerta de bloqueos LaLiga, p. ej. `probe_success{job="blackbox-http",instance!~".*google.*"} == 0 and on() probe_success{instance=~".*google.*"} == 1` sostenido 10 min (radarr y whisparr: 89.5 % de éxito a 7 días frente al 99.99 % de google) y panel de disponibilidad.
3. **blackbox-dns** (1.1.1.1:53): `probe_success` vale 0 el 100 % del tiempo ("connection refused", probablemente el gateway del ISP secuestrando DNS) y genera ~7.4k líneas de error al día. Revisar el módulo/destino para que mida algo útil.
4. **mariadb-exporter**: ~2.9k líneas de error al día porque el collector `slave_status` requiere el permiso `SLAVE MONITOR`. Dar el permiso al usuario `monitoring` o desactivar el collector; luego alerta `mysql_up == 0`.
5. **valkey-exporter** y **couchdb-exporter**: alerta de caída (`redis_up == 0`, `couchdb_up`), y panel básico.
6. **authelia**: panel de logins fallidos/correctos.
7. **grafana, wger, sftpgo, navidrome, synapse**: valorar paneles (p. ej. transferencias de SFTPGo, usuarios/plays de Navidrome para Vanity).
8. **loki, victoriametrics, alloy, coredns**: mantener para diagnóstico; opcional un dashboard de salud del stack de observabilidad.

De paso, arreglar los paneles con consultas muertas (viven en la BBDD de Grafana, no en git):

9. **"Error Logs" (dashboard Main)**: filtra `namespace="dashboard"` y `service_name!="merge-config"` (ya no existen) y omite argocd, arr, business, communications y games. Propuesta: `sum by (namespace, service_name) (count_over_time({namespace=~".+"} | detected_level = "error" [$__auto]))`, tras arreglar en origen el ruido de mc-router, blackbox-dns y mariadb-exporter.
10. **Usuarios de Immich** (dashboard immich "Users" y Vanity "👥 Usuarios"): usar `count(immich_statistics_user_usage)` del immich-exporter, que no depende del endpoint nativo de Immich.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Alertas para postgres, mariadb, valkey, couchdb y bloqueos LaLiga (blackbox-http)
- [ ] #2 blackbox-dns y mariadb-exporter dejan de generar errores
- [ ] #3 Paneles para las métricas útiles que hoy no se ven (decidir cuáles van a Vanity)
- [ ] #4 Panel "Error Logs" y paneles de usuarios de Immich muestran datos correctos
<!-- AC:END -->
