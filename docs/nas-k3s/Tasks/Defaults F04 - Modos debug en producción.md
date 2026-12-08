---
title: "Defaults F04 - Modos debug en producción"
status: To Do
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

- [ ] #1 Decisión del usuario registrada para cada uno
- [ ] #2 Los no intencionados desactivados y desplegados
- [ ] #3 Login OIDC de SFTPGo y Authelia y búsqueda de slskd siguen funcionando
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
