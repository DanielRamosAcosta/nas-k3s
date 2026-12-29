---
id: NASKS-152
title: Evitar que CrowdSec banee la navegación legítima por Seerr
status: Done
assignee: []
created_date: 2026-12-13 14:00
labels:
  - security
  - crowdsec
  - media
dependencies: []
references:
  - doc-10
  - https://docs.crowdsec.net/docs/log_processor/whitelist/create_expr/
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

CrowdSec baneó la IP de casa (escenario `crowdsecurity/http-crawl-non_statics`) por navegar en Seerr, cuyo frontend lanza ráfagas de llamadas a `/api/v1/*`. Hay que añadir una whitelist acotada para que el uso autenticado de Seerr no cuente como crawling.

## 🎯 Contexto funcional

Al abrir Seerr, el navegador pide en paralelo la ficha de cada título visible (`GET /api/v1/movie/<id>`, `/api/v1/request/<id>`…): 41 peticiones en menos de 1 s. `http-crawl-non_statics` lo toma por un crawler y banea la IP durante 4 h, lo que tira **todos** los servicios expuestos por Traefik (Photos, etc.), no solo Seerr.

## ⚙️ Contexto técnico

- Whitelist de parser en la etapa `s02-enrich`, montada vía `config.parsers.s02-enrich` del chart de CrowdSec (`lib/system/crowdsec/crowdsec.libsonnet`).
- Expresión: `evt.Meta.target_fqdn == 'seerr.danielramos.me'` + `evt.Meta.http_path startsWith '/api/v1/'` + `evt.Meta.http_status == '200'`.
- Es seguro porque Seerr exige sesión en esas rutas (sin cookie devuelve `401`, verificado con curl). Un atacante sin login sigue generando eventos 401 que cuentan para los escenarios.
- Los campos `evt.Meta.*` se sacaron de `cscli alerts inspect 8766 -d`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Whitelist de CrowdSec (parser `s02-enrich`) que descarta los eventos con `target_fqdn` de Seerr, path `/api/v1/*` y status 200
- [x] #2 Desplegado y verificado: el agente carga el parser (`cscli parsers list`) y navegar a fondo por Seerr ya no genera la alerta `http-crawl-non_statics`
- [x] #3 Postmortem del incidente en `backlog/docs/`
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Añadir `lib/system/crowdsec/seerr-api-whitelist.yaml` y montarlo en `config.parsers.s02-enrich`.
2. `tk eval` para comprobar que el ConfigMap y el montaje del DaemonSet del agente se generan bien.
3. Escribir el postmortem.
4. `/deploy` y verificar con `cscli parsers list` y `cscli explain` sobre una línea real de Seerr.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Whitelist en `lib/system/crowdsec/seerr-api-whitelist.yaml`, montada vía `config.parsers.s02-enrich` → ConfigMap `crowdsec-parsers-s02-enrich` en `/etc/crowdsec/parsers/s02-enrich/` del agente. Desplegado en la PR #469.
- Verificado tras el rollout del DaemonSet: `cscli parsers list` muestra `nas-k3s/seerr-api-whitelist` como `enabled,local`.
- `cscli explain --type traefik` con una línea real de Traefik para `GET /api/v1/movie/<id>`:
  - status 401 → no se descarta y llega a `crowdsecurity/http-crawl-non_statics` (el tráfico sin sesión sigue protegido).
  - status 200 → `ignored by whitelist (authenticated Seerr API traffic)`.
- El CLI de Obsidian falló con "No template folder configured", así que la nota se creó copiando la plantilla a mano.
- Postmortem: doc-10 (Postmortem — CrowdSec baneó la IP de casa por navegar en Seerr).
<!-- SECTION:NOTES:END -->
