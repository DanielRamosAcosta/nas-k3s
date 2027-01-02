---
id: NASKS-212
title: Poner límites de memoria a todos los contenedores
status: In Progress
assignee: []
created_date: '2027-01-02T01:37:13Z'
updated_date: '2027-01-02T01:41:35Z'
field_updated_at:
  status: '2027-01-02T01:38:47.625Z'
  content: '2027-01-02T01:41:35.191Z'
labels:
  - infra
  - reliability
dependencies: []
priority: medium
ordinal: 101000
workflow_history:
  - at: '2027-01-02T01:37:13Z'
    status: To Do
  - at: '2027-01-02T01:38:47Z'
    from: To Do
    status: In Progress
  - at: '2027-01-02T01:41:35Z'
    checked: {ac: [1, 2, 3]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Poner límite y reserva de memoria a todos los contenedores, según su consumo real, para que una fuga en una app no deje sin memoria al NAS.

## 🎯 Contexto funcional

68 de los 74 pods no tienen límite de memoria. Si uno se dispara, puede agotar la memoria de todo el NAS y tirar cualquier otro servicio. Con un límite, solo se reinicia el que falla.

## ⚙️ Contexto técnico

- Consumo medido en VictoriaMetrics: 14 días, y 30 en las apps que más gastan. En 14 días no ha habido ningún OOM, los procesos han llegado a 14,6 GB de 31 y siempre ha habido al menos 11,5 GB disponibles.
- El límite es más o menos el doble del máximo real (`container_memory_rss`, más la memoria compartida en Postgres y Jellyfin). No se usa `working_set` porque incluye caché de disco que el kernel libera solo: Deluge marcaba 17 GB y sus procesos usaban 0,35.
- Sin reserva explícita, Kubernetes reserva tanto como el límite, y la suma no cabe en el nodo.
- Java, Node y .NET calculan su memoria máxima a partir del límite del contenedor.
- Los límites suman más que la RAM: frenan una fuga, no que muchas apps se disparen a la vez.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Todos los contenedores que declara el repo, también los de los charts, tienen límite y reserva de memoria
- [x] #2 synth falla si un contenedor no declara su límite de memoria
- [x] #3 JDownloader, Immich y Seerr conservan un heap suficiente con su nuevo límite
- [ ] #4 Tras desplegar, todos los pods están sanos y ninguno ha muerto por falta de memoria
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Memory(typical, max) en el DSL, también para charts, y comprobación en synth. 2. Valores según el consumo medido. 3. Un solo despliegue, a petición del usuario.
<!-- SECTION:PLAN:END -->
