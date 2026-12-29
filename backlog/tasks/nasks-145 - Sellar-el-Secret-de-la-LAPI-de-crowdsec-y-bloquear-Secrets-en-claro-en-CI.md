---
id: NASKS-145
title: Sellar el Secret de la LAPI de crowdsec y bloquear Secrets en claro en CI
status: Done
assignee: []
created_date: 2026-12-13 10:50
labels:
  - security
  - system
  - ci
dependencies: []
references:
  - doc-9
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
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
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `manifests` ya no contiene `Secret-crowdsec-lapi-secrets.yaml`; los pods de crowdsec leen las claves de `crowdsec-lapi-sealed-secret`
- [x] #2 Valores rotados (nuevos, distintos de los publicados) sin pasar por el contexto
- [x] #3 La anotación `checksum/lapi-secret` es estable entre renders (la LAPI deja de reiniciarse en cada despliegue)
- [x] #4 LAPI, agente y bouncer de Traefik siguen funcionando tras el despliegue (agente registrado, bouncer recibiendo decisiones)
- [x] #5 CI falla si el export contiene algún `kind: Secret`
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Generar `csLapiSecret` y `registrationToken` nuevos (`openssl rand -hex 32` a fichero), sellarlos en `crowdsec-lapi-sealed-secret` (strict, `system`) y borrar los ficheros.
2. `secrets.externalSecret.name: crowdsec-lapi-sealed-secret` en los values del chart + `lapiSealedSecret` en `crowdsec.libsonnet`.
3. CI: `tk export` también en PRs y paso `Reject plain Secrets` (`grep -rlx 'kind: Secret' dist/`).
4. Desplegar y verificar LAPI, agente y bouncer.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
PR #456 (`b577e55`).

- **Render**: desaparece `Secret-crowdsec-lapi-secrets.yaml`, aparece `SealedSecret-crowdsec-lapi-sealed-secret.yaml`, LAPI/agente apuntan al nuevo nombre y `checksum/lapi-secret` pasa a ser el sha256 de la cadena vacía (`e3b0c442…`), idéntico entre renders (dos exports seguidos sin diferencias).
- **Rotación**: valores nuevos generados y sellados sin pasar por el contexto; ArgoCD podó el Secret antiguo `crowdsec-lapi-secrets` del clúster. Los ~390 valores del historial público de `manifests` ya no sirven. No se reescribe el historial (GitHub conserva los objetos publicados).
- **CI**: en la PR corrieron `Export manifests` y `Reject plain Secrets` (verde) y `Publish to manifests branch` se saltó, como debe.
- **Verificación tras el despliegue**: LAPI y agente reiniciaron una vez y quedaron Ready sin reinicios; app `crowdsec` Synced/Healthy. El agente nuevo (`crowdsec-agent-8kdg7`) se auto-registró con el token nuevo y envía heartbeat; el bouncer `traefik@…` sigue haciendo pull (09:48:55 UTC, tras el reinicio); CAPI y consola siguen activos. En Loki solo aparecen los 7 errores `no such file or directory` (GeoLite2, listas de Cloudflare/SEO bots) que la LAPI emite en cada arranque desde antes de este cambio.
- **Simplify**: aplicado el grep sin variable intermedia. Descartados: anidar las claves en `secrets.lapi` (el resto de claves de crowdsec son planas), quitar el bucle `tk eval` ahora redundante con el export (fuera del alcance; cambia cómo se ven los errores en CI) y un check de determinismo con doble export (posible mejora futura para charts con `lookup`/`rand*` fuera de Secrets).
- **Pendiente aparte**: la LAPI acumula 363 máquinas y 25 bouncers antiguos (uno por pod de agente/Traefik recreado). Se podría activar `db_config.flush.agents_autodelete` o podar con `cscli machines prune`.
<!-- SECTION:NOTES:END -->
