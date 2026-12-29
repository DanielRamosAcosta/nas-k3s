---
id: NASKS-160
title: Retoques de wger, Traefik y Synapse
status: Done
assignee: []
created_date: 2026-12-13 20:30
labels:
  - cleanup
dependencies: []
references:
  - NASKS-158
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Cuatro retoques: sacar de las plantillas públicas de wger los comentarios sobre su blindaje, leer el issuer OIDC de wger de una variable, pasar Traefik a los values estructurados del chart y renombrar la clave de la contraseña de Synapse.

## 🎯 Contexto funcional

- Las plantillas de wger se publican tal cual en la rama `manifests`, que es pública: no deben explicar cómo está blindado el login.
- Traefik debe seguir usando el certificado existente, sin pedir uno nuevo.

## ⚙️ Contexto técnico

- wger: quitar los comentarios de `wger.login.html`, `wger.provision-oidc.py` y `wger.settings.custom.py`; el porqué pasa a `wger.libsonnet`. `server_url` desde `OIDC_SERVER_URL` en el `configEnv`.
- Traefik: `certificatesResolvers`, `ports.{web,websecure}.forwardedHeaders.trustedIPs` y `ports.websecure.transport.respondingTimeouts.readTimeout` en vez de `additionalArguments`; hostPath `/data/traefik` montado en `/acme` (volumen `acme`) y sin el truco de `persistence`.
- Synapse: clave `PGPASSWORD` en `matrix-synapse-shared-sealed-secret` (cluster-wide, mismo cifrado).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Las plantillas de wger no explican el blindaje, y el porqué está en `wger.libsonnet`
- [x] #2 El Job de provisión de wger usa `OIDC_SERVER_URL` y termina bien
- [x] #3 Traefik arranca con los mismos argumentos efectivos y sirve el certificado existente sin pedir uno nuevo
- [x] #4 Synapse conecta a Postgres con la clave renombrada
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #485 (`be04758`).

- **wger**: las tres plantillas quedan sin comentarios; el porqué (contraseñas locales anuladas, reset deshabilitado, alta solo social, enlace por email, promoción del admin) está en los comentarios de `wger.libsonnet`, que no se renderiza. El Job `wger-provision-oidc` terminó bien con `OIDC_SERVER_URL`, y wger responde.
- **Traefik**: el diff de argumentos solo cambia el orden, `storage=/acme/acme.json` y que `dnschallenge=true` desaparece (lo implica `dnsChallenge.provider`). El volumen del hostPath pasa a llamarse `acme`, porque `data` es el emptyDir del chart. Tras el despliegue, `acme.json` sigue intacto (misma fecha y tamaño, 21 de octubre), photos sirve el mismo certificado (serial `06DF1A…`), y en los logs solo aparece "Testing certificate renew", sin emisión nueva.
- **Synapse**: la clave pasa a `PGPASSWORD` con el mismo texto cifrado (cluster-wide) y se inyecta con `u.envVars.fromSealedSecret`. Synapse arrancó y responde 200.
<!-- SECTION:NOTES:END -->
