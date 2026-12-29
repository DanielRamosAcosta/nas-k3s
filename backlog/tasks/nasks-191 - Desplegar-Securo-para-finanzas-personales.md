---
id: NASKS-191
title: Desplegar Securo para finanzas personales
status: In Progress
assignee: []
created_date: '2026-12-22T09:31:00Z'
updated_date: '2026-12-29T23:28:50Z'
field_updated_at:
  content: '2026-12-29T23:28:50.060Z'
labels:
  - feature
  - business
dependencies: []
references:
  - https://github.com/securo-finance/securo
  - https://docs.usesecuro.com/docs/deployment/kubernetes-prod
  - https://docs.usesecuro.com/docs/features/bank-sync/enable-banking
  - https://docs.usesecuro.com/docs/features/security/
  - src/main/kotlin/namespaces/business/wger/Wger.kt
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Desplegar Securo (gestor de finanzas personales) en `finanzas.danielramos.me`, namespace `business`, con el Postgres y el Valkey compartidos y SSO con Authelia.

## 🎯 Contexto funcional

Tener cuentas, movimientos, presupuestos e inversiones en un solo sitio y en el propio NAS, con sincronización bancaria si el banco está cubierto y con la app Android.

## ⚙️ Contexto técnico

Revisado sobre la v0.28.0 (2026-12-21). `Wger` sirve de molde: misma combinación de Postgres, Valkey, Celery y OIDC.

- **Piezas:** `backend` (uvicorn, 8000), `frontend` (nginx, 8080; sirve la web y reenvía `/api` a `BACKEND_URL`), `celery-worker` y `celery-beat`. Imágenes `ghcr.io/securo-finance/securo-backend` y `securo-frontend`.
- **Postgres:** `PostgresUser` nuevo. Exige `vector` (ya lo activa `create-user.sh`) y crea `pgcrypto`. `DATABASE_URL` (`postgresql+asyncpg://…`) lleva la contraseña dentro.
- **Valkey:** índice propio (`ValkeyDatabase`, el 6) en `REDIS_URL`; lo usan Celery y el estado del login OIDC.
- **Migraciones:** init container en `backend` con `alembic upgrade head`; worker y beat esperan con `alembic current --check-heads`.
- **OIDC:** callback `/api/auth/oidc/callback`, PKCE S256 y secreto en el cuerpo (`client_secret_post`). El admin sale de un grupo: `OIDC_SYNC_ROLES`, `OIDC_ADMIN_ROLES` y el scope `groups` en `OIDC_SCOPES`.
- **Login local:** se deja activo por la app Android, en la que no se ha encontrado soporte de OIDC. Hay que confirmarlo antes. Cerrar el registro (`REGISTRATION_ENABLED=false`) también impide el alta automática por OIDC, así que se cierra después del primer login.
- **Proxies:** `TRUSTED_PROXY_HOPS=3` (Cloudflare, Traefik y el nginx del frontend) y los rangos de Cloudflare añadidos a `TRUSTED_PROXY_NETWORKS`.
- **Secretos:** contraseña de BD, secreto OIDC y `SECRET_KEY`. Si esta cambia, se pierden las credenciales bancarias guardadas.
- **Datos:** `/data/securo` para `/app/data/attachments` y `/app/data/backups`.
- **Bancos:** Enable Banking, gratis para cuentas propias según su documentación, con Application ID, clave PEM y callback `/oauth/callback`. El permiso se renueva cada 6 meses, más o menos. Sin confirmar qué bancos españoles cubre.
- **Fuera de alcance:** agentes de IA y plugins.
- **Riesgo:** proyecto joven (marzo de 2026) con versiones casi semanales. Fijar la versión y hacer copia de la BD antes de actualizar.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Se entra con Authelia y el usuario es administrador
- [ ] #2 La app Android funciona contra el servidor y el registro de cuentas nuevas está cerrado
- [ ] #3 Una importación de CSV u OFX funciona
- [ ] #4 Un banco sincroniza, o queda documentado que no está cubierto
- [ ] #5 La BD y los adjuntos entran en las copias
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. App `Securo` con su `PostgresUser`, índice 6 de Valkey y cliente OIDC. Desplegar con `/deploy`.
2. Primer login con Authelia y comprobar que el usuario es administrador.
3. Confirmar si la app Android admite OIDC. Solo si no, poner una contraseña y activar `LOCAL_AUTH_ENABLED`.
4. Cerrar el registro, probar una importación y revisar la cobertura de Enable Banking.
5. Decidir la copia de `/data/securo`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Se arranca con `LOCAL_AUTH_ENABLED=false`, al contrario de lo previsto: con el login local activo y sin usuarios, `/api/setup/create-admin` es público y hace administrador al primero que lo llame. No activarlo antes del primer login con Authelia.
- Renovate agrupa las dos imágenes y no las fusiona solo.
- Probado en local con las imágenes 0.28.0 y el Postgres del NAS: migraciones, web, API, worker y beat arrancan; `create-admin` y `register` responden 403.

- Banco: Enable Banking (aplicación Production restringida a las cuentas propias) sincroniza Revolut. Solo trae dos años y no expone los fondos monetarios flexibles; el permiso caduca el 19-06-2027.
- Historial anterior importado por la API (`POST /api/transactions/import`) desde los CSV de Revolut, cortando por la fecha de inicio para no duplicar lo sincronizado; los saldos cuadran.
- Los fondos flexibles son una cuenta manual: cada movimiento se enlaza con `POST /api/transactions/{id}/create-counterpart`. Los nuevos no se enlazan solos; pendiente automatizarlo.
<!-- SECTION:NOTES:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @claude
created: 2026-12-29T23:28:50Z

---

Revisión del 2026-12-29: casi lista. Está desplegada, hay logins con Authelia en los logs, y las notas ya recogen la importación de CSV y la sincronización con Revolut.

Falta: probar la app Android, confirmar que el registro está cerrado y que el usuario es administrador, y comprobar que la BD y los adjuntos entran en las copias.

---
<!-- COMMENTS:END -->
