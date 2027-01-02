---
id: NASKS-211
title: Sustituir la imagen de envsubst por nginx
status: Done
assignee: []
created_date: '2027-01-02T00:30:28Z'
updated_date: '2027-01-02T01:03:23Z'
field_updated_at:
  status: '2027-01-02T01:03:23.554Z'
  content: '2027-01-02T00:35:38.737Z'
labels:
  - security
dependencies: []
priority: medium
ordinal: 100000
workflow_history:
  - at: '2027-01-02T00:30:28Z'
    status: To Do
  - at: '2027-01-02T00:30:37Z'
    from: To Do
    status: In Progress
  - at: '2027-01-02T00:35:38Z'
    checked: {ac: [1, 2]}
  - at: '2027-01-02T01:03:23Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Rellenar las plantillas de configuración con el `envsubst` de `nginx:alpine`, que ya se usa, en lugar de una imagen de terceros sin mantener desde 2018.

## 🎯 Contexto funcional

El init container `render-config` recibe los secretos de Authelia, Valkey, Immich, Matrix, Invidious, Seerr y FacturaScripts. Su imagen, `bhgedigital/envsubst`, es de un tercero, no se actualiza desde 2018 y no está fijada por digest: si alguien robara esa cuenta y la republicara, podría leer esos secretos.

## ⚙️ Contexto técnico

- `RenderTemplates` (`platform/RenderTemplates.kt`) usa `Images.NGINX`, y desaparece `Images.ENVSUBST`.
- Las dos imágenes dan la misma salida, probadas con las restricciones del clúster.
- Reinicia 8 pods. Authelia cierra las sesiones y Valkey se vacía, y pasará lo mismo cada vez que se actualice nginx.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Ningún pod usa bhgedigital/envsubst
- [x] #2 Las 7 apps arrancan con su configuración rellenada y sin errores en los logs
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado el 2-1-2027 (PR #690). Los 8 pods arrancan con la configuración rellenada. Los únicos errores fueron de conexión mientras arrancaban Valkey, Synapse e Immich.
<!-- SECTION:NOTES:END -->
