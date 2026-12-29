---
id: NASKS-128
title: Defaults F01 - Valores Helm con render idéntico
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - defaults
  - helm
dependencies: []
references:
  - doc-8
parent_task_id: NASKS-127
priority: low
ordinal: 1
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Quitar los valores A de los charts Helm cuyo render es idéntico sin ellos.

## 🎯 Contexto funcional

Lo más asequible: cero cambio en los manifiestos. Sirve para estrenar el flujo de la auditoría sin riesgo.

## ⚙️ Contexto técnico

- traefik: los 14 A (`metrics`, `ports.metrics`, `ports.websecure`, `ingressClass`, `providers.kubernetesIngress`, …).
- crowdsec: `tls`, `lapi.replicas`, `lapi.metrics`, `agent.persistentVolume.config`.
- reloader: `watchGlobally`. argocd: `externalRedis.port`, `configs.rbac.scopes`.
- `scripts/encrypt-secret.sh`: quitar `--controller-namespace kube-system`.
- Prueba: diff de `tk export` antes/después vacío; ArgoCD Synced sin rollouts.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Diff de `tk export` antes/después vacío
- [x] #2 Una PR desplegada; ArgoCD Synced y ningún rollout provocado
- [x] #3 `encrypt-secret.sh` sella correctamente un valor de prueba
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. `tk export` de referencia, quitar los valores A de los cuatro charts y el flag del script, y repetir el export para compararlos.
2. Probar `encrypt-secret.sh` en los dos ámbitos con un valor de prueba.
3. Una PR, desplegarla y verificar ArgoCD, los pods y Loki.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #409 → `230d226`: traefik (14 A: `persistence.enabled`, `ports.metrics`, `ports.websecure`, `metrics`, `logs.general`, `providers.kubernetesCRD.enabled/allowEmptyServices`, `providers.kubernetesIngress`, `service.type`, `ingressClass`), crowdsec (`tls`, `lapi.replicas`, `lapi.metrics` y su comentario, `agent.persistentVolume.config`; `agent.persistentVolume.data` se queda para la fase de C), reloader (`watchGlobally`; el bloque `values` desaparece), argocd (`externalRedis.port`, `configs.rbac.scopes`) y `scripts/encrypt-secret.sh` (`--controller-namespace kube-system` en las dos ramas).
- Descartado: nada; todas las supresiones daban el render idéntico.
- `tk export` antes/después: diff vacío (sin contar el Secret aleatorio de crowdsec ni su `checksum/lapi-secret`).
- `encrypt-secret.sh`: exit 0 y salida que empieza por `Ag` en `--cluster-wide` y en strict (`system f01-test`). No se ha guardado nada de esa salida.
- Despliegue: `manifests` = `deploy: 230d226`; traefik, crowdsec, reloader, argocd y sealed-secrets `Synced/Healthy`. Traefik, reloader, argocd y sealed-secrets mantienen el mismo pod sin reinicios nuevos.
- Crowdsec (lapi y agent) sí se recrea, pero no por este cambio: el único diff en `manifests` es el `checksum/lapi-secret` del Secret aleatorio que genera el chart, y pasa en **cada** despliegue (los commits anteriores de `manifests` tienen el mismo diff de 2 ficheros). Es un comportamiento que ya existía y queda fuera de esta fase.
- Loki: sin errores nuevos. La LAPI de crowdsec registra al arrancar los mismos 6 errores de siempre (ficheros de datos del hub y `GeoLite2-City.mmdb`), idénticos en los pods anteriores.
<!-- SECTION:NOTES:END -->
