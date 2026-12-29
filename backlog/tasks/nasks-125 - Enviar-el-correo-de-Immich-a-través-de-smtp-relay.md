---
id: NASKS-125
title: Enviar el correo de Immich a través de smtp-relay
status: Done
assignee: []
created_date: 2026-12-08 12:40
labels:
  - immich
  - smtp
  - secrets
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Immich deja de enviar correo directamente a Mailgun y pasa por `smtp-relay`, como Authelia, Grafana y wger. Se elimina `SMTP_PASSWORD` de su SealedSecret.

## 🎯 Contexto funcional

Immich es el único servicio que aún envía correo directo a Mailgun con sus propias credenciales. Centralizar en `smtp-relay` deja las credenciales de Mailgun en un solo sitio. Paso previo a portar `smtp-relay` como dependencia explícita en la migración a cdk8s y quitar `MAILER` de Immich.

## ⚙️ Contexto técnico

- `lib/media/immich/immich.config.json`: `notifications.smtp.transport` → `host: smtp-relay.system.svc.cluster.local`, `port: 587`, sin `username`/`password`. `from` y `replyTo` sin cambios.
- `lib/media/immich/immich.secrets.json`: quitar `SMTP_PASSWORD` de `immich` (el SealedSecret se genera de `secrets.immich`, el `.libsonnet` no lo nombra). `OAUTH_CLIENT_ID`/`OAUTH_CLIENT_SECRET` intactos.
- Riesgo: la documentación de Immich no garantiza que acepte SMTP sin autenticación → lo confirma el email de prueba. Si Immich exige credenciales, parar y avisar.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Transport SMTP de Immich apunta a `smtp-relay` (587) sin credenciales; `from`/`replyTo` sin cambios
- [x] #2 `SMTP_PASSWORD` fuera del SealedSecret de Immich; OAuth intacto
- [x] #3 El email de prueba de Immich se envía y el relay lo registra como `status=sent` (`{namespace="system", container="smtp-relay"} |= "status=sent"`)
- [x] #4 Sin errores SMTP en los logs de Immich tras el envío
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- #405 (`f04c543`): transport → `smtp-relay.system.svc.cluster.local:587` sin credenciales; `SMTP_PASSWORD` fuera de `immich.secrets.json` (el SealedSecret queda con `OAUTH_CLIENT_ID`/`OAUTH_CLIENT_SECRET`).
- Primer "Enviar email de prueba": "Failed to verify SMTP configuration". **No era autenticación**: el relay ofrece STARTTLS, Immich (nodemailer) lo acepta y aborta el handshake por el certificado no confiable del relay (relay: `SSL_accept error … lost connection after STARTTLS`). Immich no registra el motivo, solo lo devuelve a la UI.
- #406 (`fe44e62`): `transport.ignoreCert: true`, la misma decisión que Authelia con este relay (`tls.skip_verify: true`).
- Segundo intento OK: Immich "Se envió un correo electrónico de prueba"; relay `starttls=1 mail=1 rcpt=1 data=1` y `CE91864D4BE2 … relay=smtp.eu.mailgun.org:587 … status=sent (250 Great success)`. Sin errores SMTP en los logs de Immich.
- La consulta `{app="smtp-relay"} | json | status="sent"` no funciona: no hay etiqueta `app` en Loki y `status=sent` va dentro de `message`. Usar `{namespace="system", container="smtp-relay"} |= "status=sent"`.
<!-- SECTION:NOTES:END -->
