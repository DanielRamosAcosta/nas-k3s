---
title: "Unificar la clave del secreto compartido de BD a USER_PASSWORD"
status: Done
priority: 3
labels:
  - databases
  - secrets
parent:
references: []
created_date: 2026-12-14 10:00
---

## Description

## 📌 TLDR

Los `<app>-shared-sealed-secret` (contraseña de BD de cada app) usan como clave el nombre de la variable de entorno de la app. Pasar a `USER_PASSWORD`, la misma clave que ya usa `<db>-create-user-<user>-sealed-secret` para el mismo texto cifrado, e inyectarla con `u.envVars.fromSealedSecretKey('<VAR>', …, 'USER_PASSWORD')`.

## 🎯 Contexto funcional

Sin cambio visible: mismas variables de entorno, mismos valores. Los 11 workloads se reinician una vez al desplegar.

## ⚙️ Contexto técnico

- Apps: authelia, wger, facturascripts, grimmory, immich, invidious, seerr, sftpgo, grafana, synapse, mautrix-whatsapp.
- Fuera de alcance: crowdsec (ya usa `USER_PASSWORD`) y el lado de las bases de datos.
- Los textos cifrados cluster-wide siguen siendo válidos bajo otra clave.

## Acceptance Criteria

- [x] #1 Los 11 `<app>-shared-sealed-secret` usan la clave `USER_PASSWORD` con el mismo texto cifrado
- [x] #2 El diff de `tk export` solo cambia 14 `key:` de `secretKeyRef` y la clave de `encryptedData` en 11 SealedSecrets
- [x] #3 AGENTS.md y la skill `add-new-ddbb-user` documentan la convención
- [x] #4 Los 11 workloads arrancan bien tras el despliegue

## Implementation Plan

Cambiar la clave del mapa en cada `forEnvNamed('<app>-shared-sealed-secret', …)` (y en `facturascripts.secrets.json` / `grimmory.secrets.json`) e inyectar con `fromSealedSecretKey`, manteniendo la posición en la lista de env.

## Implementation Notes

PR #488 (`602bd32`).

- Diff de `tk export`: 14 `key:` de `secretKeyRef` (4 wger, 2 matrix, 1 en las otras 8) y la clave de `encryptedData` en 11 SealedSecrets; textos cifrados idénticos; ninguna línea `name:` cambia.
- En el clúster los 12 `*-shared-sealed-secret` exponen `USER_PASSWORD`; los 13 Deployments rotaron y están Ready; el Job `wger-provision-oidc` terminó bien; ningún "authentication failed" en Loki.
- Synapse se reinició una vez al arrancar: `UniqueViolation` en `schema_version_lock` porque el pod nuevo arrancó mientras el viejo seguía vivo (RollingUpdate). Al segundo intento arrancó y el bridge confirmó "Homeserver -> appservice connection works". No es por este cambio; pasa en cualquier rollout de Synapse.
