---
id: NASKS-213
title: Quitar a VictoriaMetrics el permiso nodes/proxy
status: Done
assignee: []
created_date: '2027-01-02T02:34:59Z'
updated_date: '2027-01-02T02:43:11Z'
field_updated_at:
  status: '2027-01-02T02:43:11.262Z'
  content: '2027-01-02T02:41:37.228Z'
labels:
  - security
  - monitoring
dependencies: []
priority: medium
ordinal: 102000
workflow_history:
  - at: '2027-01-02T02:35:00Z'
    status: To Do
  - at: '2027-01-02T02:35:08Z'
    from: To Do
    status: In Progress
  - at: '2027-01-02T02:41:37Z'
    checked: {ac: [1, 2, 3]}
  - at: '2027-01-02T02:43:11Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

VictoriaMetrics lee las métricas del nodo a través de `nodes/proxy`, un permiso que también deja ejecutar comandos en cualquier pod. Se cambia por `nodes/metrics`, leyendo directamente del kubelet.

## 🎯 Contexto funcional

Salió en una auditoría de seguridad. Quien comprometa VictoriaMetrics, o robe su token y llegue al API server, podría entrar en cualquier contenedor del NAS. VictoriaMetrics no está publicado en internet, así que antes habría que comprometerlo. No se ha probado a explotarlo.

## ⚙️ Contexto técnico

- `get` sobre `nodes/proxy` basta: el `exec` por WebSocket empieza con un GET. Las NetworkPolicies no lo frenan, porque la petición puede ir por el API server.
- Los jobs `kubernetes-nodes` y `kubernetes-cadvisor` pasan a leer `/metrics` y `/metrics/cadvisor` del kubelet (puerto 10250), con la NetworkPolicy correspondiente.
- El certificado del kubelet lo firma la CA del clúster e incluye la IP del nodo: no hace falta desactivar la verificación TLS.
- Sobra la excepción KSV-0047 de Trivy.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 VictoriaMetrics no tiene acceso a nodes/proxy en el clúster
- [x] #2 Los jobs kubernetes-nodes y kubernetes-cadvisor siguen recogiendo métricas, con las mismas etiquetas instance y job
- [x] #3 Trivy pasa sin la excepción KSV-0047
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Cambiar nodes/proxy por nodes/metrics, leer del kubelet en 10250 con su Reaches, borrar la excepción de Trivy, desplegar con /deploy y comprobar métricas y permisos
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado en la PR #699. El ServiceAccount responde no a get nodes/proxy y yes a get nodes/metrics. Los dos jobs siguen a up=1, con instance=nas y el mismo job, y un número de series similar. Trivy pasa sin la excepción KSV-0047.
<!-- SECTION:NOTES:END -->
