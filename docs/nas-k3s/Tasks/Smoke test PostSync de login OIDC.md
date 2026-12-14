---
title: "Smoke test PostSync de login OIDC"
status: To Do
priority: 2
labels:
  - reliability
  - argocd
  - authelia
  - testing
parent:
references: []
dependencies:
  - "[[Alertado de despliegues fallidos]]"
created_date: 2026-12-14 00:05
---

## Description

## 📌 TLDR

Tras cada sync de los servicios del núcleo, un Job PostSync hace un login OIDC real contra Authelia y marca el sync como fallido si no funciona.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: [[Renovate por tiers - servicios críticos sin automerge]], [[Sondas sintéticas de blackbox sobre login y rutas críticas]], [[Backup automático PreSync en apps con BBDD]], [[Smoke test PostSync de login OIDC]], [[Test de login en CI con clúster efímero (solo núcleo)]] y [[Shadow upgrade - probar la versión nueva sobre una copia de los datos]].

Muchas de las roturas del historial no fueron upgrades, sino cambios de config OIDC: el auth method de SFTPGo que fue y volvió (#464/#465), redirect_uri, scopes… Las sondas de blackbox detectan que Authelia responde, pero no que el flujo de login funciona. Este test lo comprueba justo después de desplegar.

Descartado: blue-green/canary con Argo Rollouts. Con el tráfico casi nulo del NAS, un análisis por umbral de tráfico no tiene sentido. (La tarea [[Blue-green deployments con Argo Rollouts]] figura como Done, pero no está desplegado.)

## ⚙️ Contexto técnico

- Job con `argocd.argoproj.io/hook: PostSync` en las apps del núcleo (Authelia y Traefik como mínimo).
- El Job consulta el discovery OIDC y hace el flujo authorization code con un usuario de prueba y un cliente OIDC dedicado al test (curl o un script pequeño; Playwright si hace falta seguir el portal).
- El usuario de prueba vive en `AutheliaUsers`, sin grupos ni acceso a ninguna app real, y sus credenciales van selladas.
- Un hook fallido deja el sync en estado Failed, y la alerta de despliegues fallidos que ya existe avisa.
- El script del flujo debería poder reutilizarse en [[Test de login en CI con clúster efímero (solo núcleo)]].

## Acceptance Criteria

- [ ] #1 Un Job PostSync comprueba el discovery OIDC y un login completo con un usuario de prueba
- [ ] #2 Si el test falla, el sync de ArgoCD queda marcado como fallido y llega la alerta de despliegue fallido
- [ ] #3 El usuario y el cliente OIDC de prueba no tienen acceso a ninguna app real

## Implementation Plan

## Implementation Notes
