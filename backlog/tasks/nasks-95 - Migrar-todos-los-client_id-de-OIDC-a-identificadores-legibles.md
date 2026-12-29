---
id: NASKS-95
title: Migrar todos los client_id de OIDC a identificadores legibles
status: Done
assignee: []
created_date: 2026-10-12 10:24
labels:
  - authelia
  - oidc
  - refactor
dependencies: []
references:
  - lib/auth/authelia/authelia.config.yml
  - https://www.authelia.com/configuration/identity-providers/openid-connect/clients/
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Todos los clientes OIDC de Authelia usan un `client_id` aleatorio sellado. El `client_id` **no es un secreto** en OAuth2 (viaja en la URL del navegador en cada login), así que se migran a identificadores legibles y públicos (p. ej. el slug del servicio), dejando de sellarlos. El `client_secret` sigue sellado/hasheado.

## 🎯 Contexto funcional

El `client_id` se trataba como secreto por costumbre (las guías de Authelia recomiendan un aleatorio de ~64 chars). Pero la doc de Authelia exige solo que sea único, ≤100 chars y con caracteres RFC3986 — explícitamente permite "any arbitrary value". Lo aleatorio aporta unicidad y una leve no-adivinabilidad (anti-enumeración), nunca confidencialidad. Publicarlos no abre ningún vector (sin el `client_secret` no se canjea token). La migración simplifica la config (menos entradas selladas, valores legibles en git) y es coherente con dejar los `homeserver.yaml`/configs estáticos.

Clientes OIDC actuales (9): Immich, SFTPGo, Grafana, Jellyfin, Grimmory, ArgoCD, ArgoCD CLI, FacturaScripts, Synapse. **Synapse ya se migró** en la tarea "Refactorizar config de Synapse…" (`client_id: synapse`) y sirve de patrón.

## ⚙️ Contexto técnico

Por cada cliente hay dos lados que deben coincidir exactamente:
1. **Authelia** — `lib/auth/authelia/authelia.config.yml`: cambiar `client_id: '{{ env IDENTITY_PROVIDERS_OIDC_CLIENTS_<APP>_CLIENT_ID }}'` por el valor legible en claro; quitar la entrada sellada correspondiente de `authelia.secrets.json`.
2. **Servicio consumidor** — cada app referencia su `client_id` de forma distinta (env var, config, a veces sellado en su propio `secrets.json`). Hay que localizar dónde y ponerlo en claro con el mismo valor legible.

Convención propuesta: el slug del servicio en minúsculas (`immich`, `sftpgo`, `grafana`, `jellyfin`, `grimmory`, `argocd`, `argocd-cli`, `facturascripts`). Deben ser únicos entre sí (criterio de Authelia).

Cada migración fuerza re-login OIDC de ese servicio (el cambio de `client_id` invalida sesiones en curso). Desplegar Authelia + el servicio juntos.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Convención de nombres legibles acordada y aplicada de forma única por cliente
- [x] #2 Cada cliente tiene su `client_id` legible en `authelia.config.yml` (plaintext) y en la config del servicio consumidor, con el `client_secret` intacto y sellado
- [x] #3 Eliminadas todas las entradas selladas `IDENTITY_PROVIDERS_OIDC_CLIENTS_*_CLIENT_ID` de `authelia.secrets.json` y cualquier `client_id` sellado en los `secrets.json` de cada servicio
- [x] #4 Verificado el login OIDC de cada servicio tras el despliegue (re-login forzado)
- [x] #5 `tk eval` de los entornos afectados sin errores
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Todo en una PR (los lados en git) y, nada más desplegar, cambiar a mano los lados que no están en git, aceptando unos minutos de logins rotos. Después, cerrar sesión y volver a entrar en cada app.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #492 (`fdc523b`). Slugs: `argocd`, `argocd-cli`, `facturascripts`, `grafana`, `grimmory`, `immich`, `jellyfin`, `sftpgo`.

- **En git**: Authelia con `client_id` en claro y sin las 8 `IDENTITY_PROVIDERS_OIDC_CLIENTS_*_CLIENT_ID`; Immich (`immich.config.json`), SFTPGo (`sftpgo.config.json`), Grafana (`GF_AUTH_GENERIC_OAUTH_CLIENT_ID` en el ConfigMap de env) y ArgoCD (`clientID`/`cliClientID` en `argocd-cm`) dejan de leerlo de su secreto. La skill `integrate-new-oidc-service` ya no genera ni sella el id.
- **Fuera de git**, actualizado a mano tras el despliegue y reiniciando la app para vaciar la caché:
  - Jellyfin: `<OidClientId>` en `/data/jellyfin/config/plugins/configurations/SSO-Auth.xml` (copia previa `SSO-Auth.xml.bak-20261214`).
  - Grimmory: `clientId` dentro del JSON `app_settings.oidc_provider_details` (MariaDB).
  - FacturaScripts: `oidc_providers.clientid` (Postgres).
  - Las tres enlazan usuarios por `sub`, así que no se perdió ninguna cuenta.
- El cambio de `argocd-cm` reinicia server, repo-server y application-controller por el `checksum/cm` del chart.
- Authelia perdió las sesiones al reiniciarse; la passkey la hizo el usuario (el diálogo nativo de WebAuthn no se puede aprobar desde Claude in Chrome). Grimmory, ArgoCD y ArgoCD CLI piden consentimiento por `offline_access`.
- **Verificado**: logout + login en Immich, SFTPGo, Grafana, Jellyfin, Grimmory, FacturaScripts y ArgoCD web; `argocd login --sso` OK. Traefik muestra las 8 autorizaciones con el slug y Authelia no registra `invalid_client`.
<!-- SECTION:NOTES:END -->
