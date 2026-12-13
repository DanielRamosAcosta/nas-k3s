---
title: "Retoques de wger, Traefik y Synapse"
status: In Progress
priority: 3
labels:
  - cleanup
parent:
references:
  - "[[Alinear el código con las convenciones nuevas]]"
created_date: 2026-12-13 20:30
---

## Description

## 📌 TLDR

Cuatro retoques: sacar de las plantillas públicas de wger los comentarios sobre su blindaje, leer el issuer OIDC de wger de una variable, pasar Traefik a los values estructurados del chart y renombrar la clave de la contraseña de Synapse.

## 🎯 Contexto funcional

- Las plantillas de wger se publican tal cual en la rama `manifests`, que es pública: no deben explicar cómo está blindado el login.
- Traefik debe seguir usando el certificado existente, sin pedir uno nuevo.

## ⚙️ Contexto técnico

- wger: quitar los comentarios de `wger.login.html`, `wger.provision-oidc.py` y `wger.settings.custom.py`; el porqué pasa a `wger.libsonnet`. `server_url` desde `OIDC_SERVER_URL` en el `configEnv`.
- Traefik: `certificatesResolvers`, `ports.{web,websecure}.forwardedHeaders.trustedIPs` y `ports.websecure.transport.respondingTimeouts.readTimeout` en vez de `additionalArguments`; hostPath `/data/traefik` montado en `/acme` (volumen `acme`) y sin el truco de `persistence`.
- Synapse: clave `PGPASSWORD` en `matrix-synapse-shared-sealed-secret` (cluster-wide, mismo cifrado).

## Acceptance Criteria

- [ ] #1 Las plantillas de wger no explican el blindaje, y el porqué está en `wger.libsonnet`
- [ ] #2 El Job de provisión de wger usa `OIDC_SERVER_URL` y termina bien
- [ ] #3 Traefik arranca con los mismos argumentos efectivos y sirve el certificado existente sin pedir uno nuevo
- [ ] #4 Synapse conecta a Postgres con la clave renombrada

## Implementation Plan

## Implementation Notes
