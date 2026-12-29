---
id: NASKS-136
title: Defaults F09 - mautrix-whatsapp como root y registration duplicado
status: Done
assignee: []
created_date: 2026-12-08 14:30
labels:
  - mautrix
  - matrix
  - security
dependencies:
  - NASKS-135
references:
  - doc-8
parent_task_id: NASKS-127
priority: medium
ordinal: 9
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Hacer que el bridge corra con su uid 1337 y dejar una única fuente del registration.

## 🎯 Contexto funcional

Problema real 5: nuestro `command` se salta el `su-exec` de la imagen (corre como root, contra la regla `runAsUser`); hay dos copias del registration que pueden divergir y el comentario "single source of truth" es falso.

## ⚙️ Contexto técnico

- `lib/communications/mautrix-whatsapp/*`, `lib/communications/synapse/*`.
- Decidir la fuente única del registration y quitar `-r`, el montaje, su ConfigMap y su `envsubst` (C de la auditoría).
- Revisar el owner del hostPath de datos (chown manual si hace falta).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El bridge corre como uid 1337
- [x] #2 Una sola fuente del registration; el comentario corregido
- [x] #3 Mensajes de WhatsApp siguen llegando a Matrix tras el cambio
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Comprobar (solo hashes) que los tokens del SealedSecret `matrix-registration-sealed-secret` y los de `matrix-whatsapp-appservice-sealed-secret` coinciden, y que el resto del registration es igual a la plantilla.
2. Synapse: renderizar `/appservice/registration.yaml` desde `synapse.registration.yaml` con un init container `envsubst` y quitar el SealedSecret duplicado.
3. Bridge: `runAsUser/runAsGroup/fsGroup: 1337`; quitar `-r`, el montaje, el ConfigMap y el `envsubst` del registration.
4. Una PR (dos commits, uno por servicio), desplegar y verificar.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- PR #426 → `88f7318` en `main` (squash: los dos commits por servicio quedan en uno).
- Verificación previa: los `as_token`/`hs_token` de ambas fuentes tienen el mismo hash (`shasum`) y el registration vivo sin tokens es idéntico a la plantilla, así que el cambio de fuente no cambia nada para Synapse.
- Synapse: init container `render-registration` (envsubst con `AS_TOKEN`/`HS_TOKEN` de `matrix-whatsapp-appservice-sealed-secret`) escribe en un emptyDir montado en `/appservice`; plantilla en el ConfigMap `synapse-registration-tpl`. ArgoCD podó `matrix-registration-sealed-secret` y el ConfigMap `registration-yaml` del bridge. Ahora `synapse.registration.yaml` es la fuente única; se quitó el comentario falso "single source of truth" del bridge y se explicó por qué se salta el entrypoint.
- Bridge: se mantiene el `command` (`/usr/bin/mautrix-whatsapp -n`). No basta con volver al entrypoint: `docker-run.sh` genera un registration si no existe `/data/registration.yaml` y sale, y hace `yq -i` sobre el config. En su lugar, el pod corre con `runAsUser/runAsGroup/fsGroup: 1337` (`id` → `uid=1337 gid=1337`). Confirmado en `mxmain/main.go@v0.33.0` que `-r` solo se usa con `-g`. El bridge no tiene hostPath (los datos están en Postgres), así que no hace falta `chown` en el host.
- Pruebas: pods Ready sin reinicios y app `matrix` Synced/Healthy. Synapse muestra en el log `Loaded application service … id: whatsapp` y el render da los mismos hashes de token. El bridge registra `Homeserver -> appservice connection works` (ping 200) y `Successfully authenticated` + `Connected to WhatsApp socket` (CONNECTED). `GET /_matrix/client/versions` responde 200 (también desde el pod del bridge hacia Synapse). No hay errores de token/registration en Loki. Los únicos ERR son del pod viejo durante el solape del rolling update (`Stream replaced`, que pasa en cada despliegue); en el nuevo solo aparecen los WRN habituales `No LID for PN portal`.
- **Pendiente (AC #3):** desde el despliegue (15:59Z) no ha llegado ningún mensaje de WhatsApp; el último puenteado fue a las 15:42Z y en las ~35 min siguientes que observé no hubo ninguno. El tráfico es bajo (1–17 mensajes/h en las últimas 24 h). El socket de WhatsApp sigue vivo y recibe notificaciones, y los dos tokens funcionan en ambos sentidos (ping AS→HS con `as_token` y transacción HS→AS con `hs_token`, ambos 200). Para cerrar: comprobar que hay eventos de `@whatsapp_*` con `received_ts` posterior a 15:59Z en la tabla `events` de Synapse y poner `status: Done`.
- AC #3 verificado: el pod nuevo del bridge procesó eventos de portales (mensajes) hacia las 16:47 UTC, casi una hora después del despliegue de las 15:59 UTC.
<!-- SECTION:NOTES:END -->
