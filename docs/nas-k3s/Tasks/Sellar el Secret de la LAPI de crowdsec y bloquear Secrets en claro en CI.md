---
title: "Sellar el Secret de la LAPI de crowdsec y bloquear Secrets en claro en CI"
status: In Progress
priority: 1
labels:
  - security
  - system
  - ci
parent:
references:
  - "[[Auditoría de recursos sin uso]]"
created_date: 2026-12-13 10:50
---

## Description

## 📌 TLDR

El chart de crowdsec renderiza `system/crowdsec-lapi-secrets` como un Secret en claro con valores aleatorios en cada `tk export`, y CI lo publica en la rama `manifests` del repo público. Pasarlo a un SealedSecret propio vía `secrets.externalSecret`, rotar los valores y hacer que CI falle si el export contiene algún `kind: Secret`.

## 🎯 Contexto funcional

- `csLapiSecret` firma los JWT de las máquinas de la LAPI; `registrationToken` permite el auto-registro de agentes desde `127.0.0.1/32`, `10.0.0.0/8` y `172.16.0.0/12`. La LAPI es un Service ClusterIP sin IngressRoute: explotarlo requiere estar dentro del clúster (impacto bajo), pero son credenciales publicadas en ~390 commits de `manifests`.
- Efecto colateral del mismo bug: la anotación `checksum/lapi-secret` cambia en cada render, así que la LAPI se reinicia en cada despliegue.

## ⚙️ Contexto técnico

- El chart (0.23.0) toma los valores de `lapi.secrets.*` o hace `lookup` del Secret existente. `tk export` no tiene acceso al clúster, así que el `lookup` falla y genera valores aleatorios.
- Con `secrets.externalSecret.name`, el chart no renderiza su Secret y todos los pods (LAPI, agente, appsec) leen `csLapiSecret`/`registrationToken` del Secret indicado.
- SealedSecret `crowdsec-lapi-sealed-secret` (strict, ns `system`) con valores nuevos generados a fichero y sellados con `scripts/encrypt-secret.sh`, sin pasar por el contexto.
- CI (`.github/workflows/validate.yml`): exportar también en PRs y fallar si algún manifest exportado es `kind: Secret`.
- Descartado reescribir el historial de `manifests`: GitHub conserva los objetos ya publicados y la rotación deja sin valor los antiguos.

## Acceptance Criteria

- [ ] #1 `manifests` ya no contiene `Secret-crowdsec-lapi-secrets.yaml`; los pods de crowdsec leen las claves de `crowdsec-lapi-sealed-secret`
- [ ] #2 Valores rotados (nuevos, distintos de los publicados) sin pasar por el contexto
- [ ] #3 La anotación `checksum/lapi-secret` es estable entre renders (la LAPI deja de reiniciarse en cada despliegue)
- [ ] #4 LAPI, agente y bouncer de Traefik siguen funcionando tras el despliegue (agente registrado, bouncer recibiendo decisiones)
- [ ] #5 CI falla si el export contiene algún `kind: Secret`

## Implementation Plan

## Implementation Notes
