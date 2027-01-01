---
id: NASKS-207
title: Publicar solo las rutas necesarias de Synapse y Grafana
status: In Progress
assignee: []
created_date: '2027-01-01T15:09:49Z'
updated_date: '2027-01-01T15:09:56Z'
field_updated_at:
  status: '2027-01-01T15:09:56.629Z'
  content: '2027-01-01T15:09:56.629Z'
labels:
  - security
  - traefik
  - matrix
  - monitoring
dependencies: []
references:
  - https://element-hq.github.io/synapse/latest/reverse_proxy.html
priority: medium
ordinal: 96000
workflow_history:
  - at: '2027-01-01T15:09:49Z'
    status: To Do
  - at: '2027-01-01T15:09:56Z'
    from: To Do
    status: In Progress
    checked: {ac: [4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Que los hosts de Synapse y Grafana publiquen solo las rutas que usan sus clientes, y dejen las internas (administración y métricas) dentro del clúster.

## 🎯 Contexto funcional

Hoy un `IngressRoute` publica todas las rutas de su host. En estas dos apps algunas son internas: nadie las necesita desde fuera, y las usan solo otros pods.

- **Synapse**: los clientes de Matrix necesitan `/_matrix`, `/_synapse/client` y `/.well-known/matrix`. Las demás rutas de `/_synapse` son para administrar el servidor o para hablar con Matrix Authentication Service.
- **Grafana**: `/metrics` solo lo lee VictoriaMetrics.

## ⚙️ Contexto técnico

- El DSL gana una forma de elegir las rutas que publica un `IngressRoute`: todas (por defecto), solo unos prefijos, o todas menos uno.
- En Synapse, una lista de lo permitido: si una versión nueva añade otra ruta interna, no se publica.
- Traefik da prioridad a la regla más larga, y el login de Matrix va a Matrix Authentication Service con una regla propia: cada prefijo tiene que ser una ruta aparte, más corta que la del login.
- Matrix Authentication Service, el puente de WhatsApp y VictoriaMetrics usan los Services internos, así que no les afecta.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Synapse publica solo /_matrix, /_synapse/client y /.well-known/matrix
- [ ] #2 Grafana no publica /metrics, y VictoriaMetrics sigue recogiendo sus métricas
- [ ] #3 El login y el envío de mensajes funcionan en Element, también con el puente de WhatsApp
- [x] #4 El resto de apps genera los mismos manifiestos
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `PublishedPaths` en el DSL de Traefik: todas las rutas, solo unos prefijos o todas menos uno.
2. Synapse con la lista de prefijos de los clientes; Grafana con todas menos `/metrics`.
3. Golden master: solo cambian matrix y grafana.
4. Desplegar y comprobar las rutas desde fuera, el login y los mensajes en Element, y las métricas de Grafana.
<!-- SECTION:PLAN:END -->
