---
id: NASKS-186
title: Actualizar la imagen de seerr al HEAD actual de la PR 2715 de OIDC
status: Done
assignee: []
created_date: '2026-12-21T12:20:00Z'
updated_date: '2026-12-29T23:28:49Z'
field_updated_at:
  status: '2026-12-29T23:28:49.159Z'
  content: '2026-12-29T23:28:49.159Z'
labels:
  - seerr
  - oidc
  - upgrade
dependencies:
  - NASKS-94
references:
  - https://github.com/seerr-team/seerr/pull/2715
priority: medium
workflow_history:
  - at: '2026-12-29T23:28:49Z'
    from: In Progress
    status: Done
    checked: {ac: [1, 2, 3, 4, 5]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

La PR #2715 (OIDC) de seerr sigue sin fusionar, pero el autor la rebaseó el 10-12 con fixes de seguridad. Reconstruir `homelab-build` de nuestro fork sobre el HEAD actual de la PR, publicar la imagen nueva y desplegarla.

## 🎯 Contexto funcional

Nuestra imagen (`sha-d2a5a2b`) parte del estado de la PR del 10-10. Desde entonces la PR añade: redirect consistente al vincular cuentas, **comprobación de permisos al desvincular una cuenta** (seguridad) y tests de seguridad; además arrastra `develop` hasta el 05-12 (nuestra rama iba 86 commits por detrás de `develop`, la PR 12).

## ⚙️ Contexto técnico

- Estado de la PR (21-12): `OPEN`, `CONFLICTING` con `develop`, `CHANGES_REQUESTED`; HEAD `e92f6de` en `michaelhthomas/seerr:feat/oidc-login-basic`.
- Migraciones Postgres: `1742858617989-AddLinkedAccount` mantiene nombre (no se re-ejecuta); la única nueva es `1794666034616-AddMediaPlexRatingKeys` (upstream, aditiva).
- Procedimiento: `homelab-build` = `e92f6de` + cherry-pick de los 2 commits de CI (`76a5b9d` workflow, `d2a5a2b` tag por sha corto) → force-push → el workflow `Homelab image` publica `sha-<short>` → bump de `Images.SEERR` en `Versions.kt` → `/deploy`.
- Rollback: la imagen `sha-d2a5a2b` sigue en ghcr; el backup de Postgres previo cubre la migración.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `homelab-build` del fork apunta al HEAD actual de la PR, con solo nuestros commits de CI encima
- [x] #2 La imagen `sha-<nuevo>` está publicada en ghcr y fijada en `Versions.kt`
- [x] #3 Backup de Postgres hecho antes del despliegue
- [x] #4 seerr arranca y las migraciones se aplican sin errores (Loki)
- [x] #5 El login OIDC con Authelia funciona y las cuentas vinculadas existentes se conservan
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Reconstruir y force-pushear `homelab-build`.
2. Esperar al workflow y verificar la imagen en ghcr.
3. Backup ad-hoc de Postgres (skill `postgres-create-backup`).
4. Bump de `Images.SEERR`, `golden-master.sh` (diff solo en seerr) y `/deploy`.
5. Verificar arranque/migraciones en Loki y login OIDC.
<!-- SECTION:PLAN:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
Imagen sha-7f5fa8d, construida sobre el HEAD e92f6de de la PR #2715, desplegada el 2026-12-21 (#552) tras un backup de Postgres. Los callbacks OIDC de seerr responden bien el 21, 22, 25 y 26 de diciembre.
<!-- SECTION:FINAL_SUMMARY:END -->
