---
id: NASKS-153
title: Migrar la generación de Applications de Argo CD a ApplicationSet
status: To Do
assignee: []
created_date: '2026-12-13T14:00:00Z'
updated_date: '2026-12-29T23:28:49Z'
field_updated_at:
  content: '2026-12-29T23:28:49.544Z'
labels:
  - argocd
  - system
dependencies: []
references:
  - doc-9
  - NASKS-151
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Hoy las 46 Applications de Argo CD las genera Jsonnet (patrón app-of-apps). Sustituirlo por un ApplicationSet con generador de directorios sobre la rama `manifests`, que es el mecanismo nativo de Argo CD para generar muchas Applications parecidas. Encaja hacerlo durante la migración a cdk8s.

## 🎯 Contexto funcional

- El controlador de ApplicationSet ya corre (el chart 9.4.10 no permite desactivarlo) sin ningún ApplicationSet: 1m de CPU y 32 MiB.
- Con un ApplicationSet, añadir un servicio sería solo crear su carpeta en `manifests`; desaparece el código que hoy descubre etiquetas `app` y genera las Applications.

## ⚙️ Contexto técnico

- Hoy: `environments/argocd/main.jsonnet` importa todos los entornos, `u.argocd.buildAppsMap` extrae las etiquetas `app` y `u.argocd.app()` genera cada Application (finalizer `resources-finalizer.argocd.argoproj.io`, `prune`, `selfHeal`, `ServerSideApply`, `CreateNamespace`). La Application raíz `argocd` las contiene.
- Propuesta: un `ApplicationSet` con `generators: [{git: {directories: [{path: '*'}], revision: manifests}}]` y una plantilla con la misma syncPolicy.
- **Riesgos a resolver antes**:
  - **Adopción sin borrado**: las Applications llevan el finalizer de cascada. Si el ApplicationSet las recrea (o la raíz poda las actuales antes de que el ApplicationSet las adopte), se borran todos sus recursos. Hay que planificar la adopción (mismo nombre, quitar las Applications del render de la raíz sin podarlas, o quitar temporalmente el finalizer) y probarla con una app sin estado.
  - **Namespace de destino por app**: la plantilla necesita el namespace de cada app (hoy sale del `spec.json` del entorno). Opciones: codificarlo en la ruta (`<namespace>/<app>/`), confiar en el `metadata.namespace` que Tanka ya pone en cada recurso, o un generador de lista/matriz.
  - Excepciones: la propia Application `argocd` (ServerSideApply por el CRD de applicationsets) y cualquier app que necesite opciones distintas.
- Hacerlo junto con la migración a cdk8s, que reescribe de todas formas la generación de Applications.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Un ApplicationSet genera las Applications de todos los servicios con la misma syncPolicy que hoy
- [ ] #2 La migración adopta las Applications existentes sin borrar ni recrear ningún recurso del clúster
- [ ] #3 Añadir un servicio nuevo no requiere tocar la configuración de Argo CD
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @claude
created: 2026-12-29T23:28:49Z

---

Se archiva sin hacer: el DSL de Kotlin ya genera una Application por cada app de Main.kt, así que añadir un servicio no exige tocar Argo CD. El ApplicationSet aportaría poco frente al riesgo de que el finalizer de cascada borre recursos durante la adopción.

---
<!-- COMMENTS:END -->
