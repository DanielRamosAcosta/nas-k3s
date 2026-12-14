---
title: "Test de login en CI con clúster efímero (solo núcleo)"
status: To Do
priority: 3
labels:
  - ci
  - testing
  - authelia
  - reliability
parent:
references: []
dependencies:
  - "[[Smoke test PostSync de login OIDC]]"
created_date: 2026-12-14 00:05
---

## Description

## 📌 TLDR

En las PRs que tocan servicios críticos, levantar en CI un k3d con solo el núcleo (Traefik, Authelia, Postgres vacío y un cliente OIDC de juguete) y hacer un login real antes de fusionar.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: [[Renovate por tiers - servicios críticos sin automerge]], [[Sondas sintéticas de blackbox sobre login y rutas críticas]], [[Backup automático PreSync en apps con BBDD]], [[Smoke test PostSync de login OIDC]], [[Test de login en CI con clúster efímero (solo núcleo)]] y [[Shadow upgrade - probar la versión nueva sobre una copia de los datos]].

Es la versión preventiva del smoke test PostSync: detecta la rotura antes de que llegue al NAS. El alcance se limita a propósito al núcleo. Levantar apps reales (FacturaScripts, Immich…) exige instalarlas, darles datos y configurarlas, y no compensa. Para esas está [[Shadow upgrade - probar la versión nueva sobre una copia de los datos]].

## ⚙️ Contexto técnico

- Job de GitHub Actions condicionado a cambios en los servicios críticos (paths o etiqueta de Renovate).
- k3d o kind; aplicar los manifiestos sintetizados de Traefik, Authelia y Postgres, con los secretos sustituidos por valores de test (los SealedSecrets no se pueden abrir en CI).
- Un cliente OIDC de juguete (oauth2-proxy o una página mínima) registrado en Authelia solo para el test.
- Playwright o el mismo script del smoke test PostSync hace el login completo; si falla, la PR falla.
- Lo difícil es generar una variante de test del núcleo (secretos, dominio, TLS). Con el DSL de Kotlin podría ser un `render` alternativo en lugar de parchear YAML.

## Acceptance Criteria

- [ ] #1 Las PRs que tocan servicios críticos levantan un clúster efímero con Traefik, Authelia, Postgres vacío y un cliente OIDC de juguete
- [ ] #2 Un login completo se ejecuta en CI y la PR falla si no funciona
- [ ] #3 Ninguna app real entra en el test

## Implementation Plan

## Implementation Notes
