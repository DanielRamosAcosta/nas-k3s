---
id: NASKS-214
title: Limitar los Secrets que puede leer Traefik con un namespace ingress
status: In Progress
assignee: []
created_date: '2027-01-02T02:42:07Z'
updated_date: '2027-01-02T02:46:31Z'
field_updated_at:
  status: '2027-01-02T02:46:31.602Z'
  content: '2027-01-02T02:46:31.602Z'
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
- [ ] #1 La ServiceAccount de Traefik no puede leer Secrets fuera del namespace ingress
- [x] #2 En ingress solo hay los Secrets que referencia un recurso de Traefik, y un test lo comprueba
- [ ] #3 Todas las webs publicadas responden como antes del cambio
- [ ] #4 Se siguen exigiendo el certificado de cliente de Cloudflare y el basic auth de Invidious
- [x] #5 Un ensayo con los manifiestos reales en un k3s local pasa antes de desplegar
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Namespace ingress, Role propio y Secrets resellados. 2. Rutas, middlewares y TLS en ingress, con un ExternalName por Service. 3. Comprobación en synth y tests. 4. Ensayo en k3s local. 5. Despliegue en un solo paso y verificación de todas las webs.
<!-- SECTION:PLAN:END -->
