---
title: "Defaults F04 - Modos debug en producción"
status: Done
priority: 3
labels: [logging, config]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F03 - URL de Argo CD en notificaciones]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 4
---

## Description

## 📌 TLDR

Decidir y desactivar los modos debug activos: `sftpgo oidc.debug`, `authelia log.level: debug` y `slskd debug`.

## 🎯 Contexto funcional

Problema real 7: probablemente restos de depuración; generan ruido en Loki y pueden exponer datos de más en los logs.

## ⚙️ Contexto técnico

- `lib/media/sftpgo/sftpgo.config.json`, `lib/auth/authelia/authelia.config.yml`, `lib/arr/slskd/slskd.config.json`.
- Confirmar con el usuario si alguno es intencionado antes de quitarlo.

## Acceptance Criteria

- [x] #1 Decisión del usuario registrada para cada uno
- [x] #2 Los no intencionados desactivados y desplegados
- [x] #3 Login OIDC de SFTPGo y Authelia y búsqueda de slskd siguen funcionando
- [x] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [x] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

1. Confirmar con el usuario que ninguno de los tres modos debug era intencionado.
2. Una PR por servicio volviendo al default (`oidc.debug` de sftpgo, `log.level` de authelia, `debug` de slskd).
3. Desplegar y verificar health y login OIDC de cada uno.

## Implementation Notes

- Decisión del usuario: ninguno de los tres era intencionado (restos de depuración) → se quitan.
- PR #415 → `eb518a8` (`fix(sftpgo): disable OIDC debug logging in production`).
- PR #416 → `f25bcb5` (`fix(authelia): drop debug log level and use the default info`).
- PR #417 → `862e70a` (`fix(slskd): disable debug logging in production`).
- Pruebas (tras el reinicio del NAS de las 14:47 UTC, con los tres cambios ya desplegados): authelia `/api/health` 200; slskd `/health` `Healthy`; sftpgo `/healthz` ok; el login OIDC de argocd redirige a Authelia. Pods Ready, sin errores nuevos en Loki.
- Descartado: nada.
