---
id: NASKS-210
title: Declarar en el DSL las conexiones de red de cada app
status: In Progress
assignee: []
created_date: '2027-01-01T17:58:52Z'
updated_date: '2027-01-01T18:03:47Z'
field_updated_at:
  content: '2027-01-01T18:03:47.663Z'
labels: []
dependencies: []
references:
  - src/main/kotlin/platform/NasApp.kt
priority: high
type: feature
ordinal: 99000
workflow_history:
  - at: '2027-01-01T17:58:52Z'
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Cada app declara en el DSL las conexiones que inicia, y de ahí salen las NetworkPolicies. Lo que no se declara queda cerrado.

## 🎯 Contexto funcional

Una app solo debe ver lo que usa, igual que ya ocurre con sus ficheros, su usuario y sus bases de datos. Declarar cada conexión deja además escrito de qué depende cada app.

## ⚙️ Contexto técnico

- k3s ya incluye un controlador de NetworkPolicy; no hace falta cambiar de CNI.
- `Reaches(...)` se escribe en el pod que inicia la conexión y genera la salida del cliente y la entrada del servidor.
- `IngressRoute`, `MetricsPort`/`Scrape` y `ClusterAccess`/`NamespaceAccess` ya son explícitos y cuentan como permiso.
- `Unrestricted()` marca las apps sin migrar; la lista se vacía por grupos y al final un test la prohíbe.
- Si un manifiesto nombra el Service de otra app sin su `Reaches`, `synth` falla.
- Los Jobs necesitan una etiqueta estable, así que se ejecutan de nuevo una vez.
- Cada paso es una PR reversible, con prueba manual de los servicios afectados antes de la siguiente.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Un pod que no declara nada no tiene entrada, ni salida, ni DNS
- [ ] #2 Cada conexión se declara una sola vez, en quien la inicia
- [ ] #3 synth falla si una app nombra el Service de otra sin declararlo
- [ ] #4 Todas las apps están migradas y un test impide usar Unrestricted()
- [ ] #5 kube-system tiene políticas y el DNS del clúster sigue funcionando
- [ ] #6 Tras cada PR, el usuario ha probado a mano los servicios afectados antes de seguir
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Mecanismo en el DSL, con todas las apps en `Unrestricted()`. Los Jobs reciben la etiqueta `name` y se ejecutan otra vez.
2. Piloto con una app pequeña.
3. Resto de apps, por grupos, con prueba manual entre una PR y la siguiente.
4. Charts de Helm y `kube-system`.
5. Denegación por defecto en cada namespace y test contra `Unrestricted()`.
<!-- SECTION:PLAN:END -->
