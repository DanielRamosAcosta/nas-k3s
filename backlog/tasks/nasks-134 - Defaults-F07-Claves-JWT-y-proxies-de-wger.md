---
id: NASKS-134
title: Defaults F07 - Claves JWT y proxies de wger
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - wger
  - bug
  - auth
dependencies:
  - NASKS-133
references:
  - doc-8
parent_task_id: NASKS-127
priority: medium
ordinal: 7
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Configurar `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY` en wger, retirar `SIGNING_KEY` y revisar `NUMBER_OF_PROXIES`.

## 🎯 Contexto funcional

Problema real 3: wger 2.7 ya no lee `SIGNING_KEY`; sin las claves JWT la autenticación por token puede no funcionar (app móvil). Además hay dos saltos de proxy (Traefik + nginx) y `NUMBER_OF_PROXIES=1`.

## ⚙️ Contexto técnico

- Confirmar primero en Loki el aviso de JWT.
- Generar el par de claves redirigiendo a fichero y sellarlo sin que pase por el contexto (`encrypt-secret.sh`).
- `lib/business/wger/wger.libsonnet`, `wger.secrets.json`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Aviso de JWT confirmado (o descartado) en Loki
- [x] #2 Claves JWT selladas y desplegadas; `SIGNING_KEY` retirado
- [x] #3 Login de la app/API por token funciona
- [x] #4 `NUMBER_OF_PROXIES` correcto y la IP real del cliente aparece en wger
- [x] #5 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #6 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Confirmar en Loki el aviso de JWT.
2. Generar el par con `manage.py generate-jwt-keys` dentro del pod (salida a fichero), sellar cada clave en strict (`business`/`wger-sealed-secret`) y borrar los ficheros.
3. Sustituir `SIGNING_KEY` por `JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY` en `wger.secrets.json`.
4. Calcular `NUMBER_OF_PROXIES` según la cadena real de `X-Forwarded-For` y registrarla en el log de nginx para verificarla.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #422 (`25b4cfa`).
- Aviso confirmado en Loki antes del cambio: `main.py:117: UserWarning: JWT_PRIVATE_KEY / JWT_PUBLIC_KEY are not set…` en web, celery y el Job. Tras el despliegue ya no aparece en ningún pod nuevo.
- Claves: wger 2.7 espera un JWK RS256 en base64 urlsafe (`generate-jwt-keys`; `main.py` lo pasa a PEM con `jwk_b64_to_pem`), no un PEM. Selladas en strict en `wger-sealed-secret`; `SIGNING_KEY` retirado (en el libsonnet no aparecía, va por `envFrom` del secreto).
- Prueba JWT sin contraseñas: `/api/v2/token/verify` y `/api/v2/token/refresh` responden 401 `token_not_valid` (no 500); un `AccessToken` RS256 firmado dentro del pod y usado contra `/api/v2/userprofile/` da 200 (firma y verificación con el par nuevo). No existe `/api/v2/token` (obtención) en 2.7: el login de la app va por `allauth/app/v1` (responde 400 sin credenciales).
- `NUMBER_OF_PROXIES` 1 → 3: `gym` está detrás de Cloudflare, Traefik confía en sus rangos y nginx añade la IP de Traefik, así que wger recibe `cliente, IP de Cloudflare, IP de Traefik`. DRF toma `XFF[-min(N, len)]`, así que 3 da el cliente también en accesos directos sin Cloudflare (2 entradas). django-axes no usa este valor (ipware). Añadido `forwarded_for` (`$http_x_forwarded_for`) al log JSON de nginx: una petición externa aparece con `forwarded_for = <IP pública propia>, <IP de Cloudflare>`, la IP pública coincide con la del equipo de prueba.
- Pods `wger`, `celery-worker` y `celery-beat` Ready sin reinicios, App Synced/Healthy; en Loki solo los 401/404 de las pruebas y los `connect() failed` de nginx mientras arranca gunicorn (ya ocurrían en cada arranque).
<!-- SECTION:NOTES:END -->
