---
id: NASKS-214
title: Limitar los Secrets que puede leer Traefik con un namespace ingress
status: Done
assignee: []
created_date: '2027-01-02T02:42:07Z'
updated_date: '2027-01-02T03:01:23Z'
field_updated_at:
  status: '2027-01-02T03:01:23.723Z'
  content: '2027-01-02T02:58:51.692Z'
labels:
  - security
  - traefik
dependencies: []
priority: high
ordinal: 103000
workflow_history:
  - at: '2027-01-02T02:42:07Z'
    status: To Do
  - at: '2027-01-02T02:46:31Z'
    from: To Do
    status: In Progress
    checked: {ac: [2, 5]}
  - at: '2027-01-02T02:58:51Z'
    checked: {ac: [1, 3, 4]}
  - at: '2027-01-02T03:01:23Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR
Que Traefik solo pueda leer por la API de Kubernetes los dos Secrets que usa, con un namespace `ingress` dedicado.

## 🎯 Contexto funcional
Traefik es lo más expuesto a internet y su ClusterRole le deja leer todos los Secrets del clúster, incluidas las claves de Sealed Secrets, que descifran lo sellado en este repo público. Comprometerlo equivale hoy a comprometerlo todo.

## ⚙️ Contexto técnico
Traefik crea siempre un informer de Secrets en cada namespace que vigila, y limitarlo con `resourceNames` lo deja sin rutas. Por eso se separa lo que vigila: rutas, middlewares, TLSOption, TLSStore y los dos Secrets referenciados viven en `ingress`, con un Service `ExternalName` hacia cada Service real. El chart deja de crear su RBAC y Traefik recibe un Role solo en `ingress`.

Descartado: `rbac.namespaced` sobre los namespaces de las apps (seguiría leyendo unos 90 Secrets), el proveedor Gateway (exige ClusterRole) y el proveedor file (coste alto para quitar un token ya casi sin permisos).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 La ServiceAccount de Traefik no puede leer Secrets fuera del namespace ingress
- [x] #2 En ingress solo hay los Secrets que referencia un recurso de Traefik, y un test lo comprueba
- [x] #3 Todas las webs publicadas responden como antes del cambio
- [x] #4 Se siguen exigiendo el certificado de cliente de Cloudflare y el basic auth de Invidious
- [x] #5 Un ensayo con los manifiestos reales en un k3s local pasa antes de desplegar
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Namespace ingress, Role propio y Secrets resellados. 2. Rutas, middlewares y TLS en ingress, con un ExternalName por Service. 3. Comprobación en synth y tests. 4. Ensayo en k3s local. 5. Despliegue en un solo paso y verificación de todas las webs.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado el 2027-01-02 en la PR #701, todo en un paso. Las 16 webs responden como antes; Traefik solo lista Secrets en ingress. Durante el cambio external-dns borró siete CNAME y los recreó 11 s después: al mover un IngressRoute de namespace, Argo lo crea y borra en el mismo sync y external-dns puede ver el hueco. Quedan para otras tareas los plugins que se descargan al arrancar y los permisos de Reloader y kube-state-metrics sobre los Secrets.
<!-- SECTION:NOTES:END -->
