---
id: NASKS-209
title: Quitar de nut-exporter las credenciales que no usa
status: Done
assignee: []
created_date: '2027-01-01T17:05:09Z'
updated_date: '2027-01-01T17:19:24Z'
field_updated_at:
  content: '2027-01-01T17:11:59.624Z'
  status: '2027-01-01T17:19:24.780Z'
labels: []
dependencies: []
references:
  - src/main/kotlin/namespaces/monitoring/nutexporter/NutExporter.kt
priority: medium
ordinal: 98000
workflow_history:
  - at: '2027-01-01T17:05:09Z'
    status: In Progress
  - at: '2027-01-01T17:11:59Z'
    checked: {ac: [1, 2, 3]}
  - at: '2027-01-01T17:19:24Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

`nut-exporter` lee el estado del SAI sin necesitar usuario ni contraseña, así que se le quitan.

## 🎯 Contexto funcional

Las credenciales solo hacen falta para dar órdenes al SAI, y el exporter solo lee su estado. Cada app debe tener únicamente los secretos que usa.

## ⚙️ Contexto técnico

- El servidor NUT permite leer las variables sin identificarse, y el exporter solo se autentica si recibe `--nut.username`.
- Probado con una segunda instancia sin usuario: expone las mismas métricas.
- Desaparecen el argumento, `Secrets.kt` y el SealedSecret `nut-exporter-sealed-secret`. Argo CD debe borrar también el Secret que salía de él.
- El usuario de NUT sigue en el host, que lo usa para su propia monitorización.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 nut-exporter arranca sin usuario ni contraseña de NUT
- [x] #2 VictoriaMetrics sigue recogiendo las métricas del SAI tras el despliegue
- [x] #3 El SealedSecret y el Secret de nut-exporter ya no existen en el clúster
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado en la PR #667. El pod nuevo arranca sin argumentos ni variables; VictoriaMetrics recoge las métricas del SAI después del cambio. Argo CD borró el SealedSecret y el Secret desapareció con él.
<!-- SECTION:NOTES:END -->
