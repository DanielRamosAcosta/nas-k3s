---
title: "Enviar el correo de Immich a través de smtp-relay"
status: In Progress
priority: 3
labels: [immich, smtp, secrets]
parent:
references: []
created_date: 2026-12-08 12:40
---

## Description

## 📌 TLDR

Immich deja de enviar correo directamente a Mailgun y pasa por `smtp-relay`, como Authelia, Grafana y wger. Se elimina `SMTP_PASSWORD` de su SealedSecret.

## 🎯 Contexto funcional

Immich es el único servicio que aún envía correo directo a Mailgun con sus propias credenciales. Centralizar en `smtp-relay` deja las credenciales de Mailgun en un solo sitio. Paso previo a portar `smtp-relay` como dependencia explícita en la migración a cdk8s y quitar `MAILER` de Immich.

## ⚙️ Contexto técnico

- `lib/media/immich/immich.config.json`: `notifications.smtp.transport` → `host: smtp-relay.system.svc.cluster.local`, `port: 587`, sin `username`/`password`. `from` y `replyTo` sin cambios.
- `lib/media/immich/immich.secrets.json`: quitar `SMTP_PASSWORD` de `immich` (el SealedSecret se genera de `secrets.immich`, el `.libsonnet` no lo nombra). `OAUTH_CLIENT_ID`/`OAUTH_CLIENT_SECRET` intactos.
- Riesgo: la documentación de Immich no garantiza que acepte SMTP sin autenticación → lo confirma el email de prueba. Si Immich exige credenciales, parar y avisar.

## Acceptance Criteria

- [ ] #1 Transport SMTP de Immich apunta a `smtp-relay` (587) sin credenciales; `from`/`replyTo` sin cambios
- [ ] #2 `SMTP_PASSWORD` fuera del SealedSecret de Immich; OAuth intacto
- [ ] #3 El email de prueba de Immich se envía y aparece como `status="sent"` en `{app="smtp-relay"} | json`
- [ ] #4 Sin errores SMTP en los logs de Immich tras el envío

## Implementation Plan

## Implementation Notes
