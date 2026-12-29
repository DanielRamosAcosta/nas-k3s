---
id: NASKS-165
title: Smoke test PostSync de login OIDC
status: To Do
assignee: []
created_date: 2026-12-14 00:05
labels:
  - reliability
  - argocd
  - authelia
  - testing
dependencies:
  - NASKS-23
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Tras cada sync de los servicios del núcleo, un Job PostSync hace un login OIDC real contra Authelia y marca el sync como fallido si no funciona.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: NASKS-163 (Renovate por tiers - servicios críticos sin automerge), NASKS-166 (Sondas sintéticas de blackbox sobre login y rutas críticas), NASKS-162 (Backup automático PreSync en apps con BBDD), NASKS-165 (Smoke test PostSync de login OIDC), NASKS-167 (Test de login en CI con clúster efímero (solo núcleo)) y NASKS-164 (Shadow upgrade - probar la versión nueva sobre una copia de los datos).

Muchas de las roturas del historial no fueron upgrades, sino cambios de config OIDC: el auth method de SFTPGo que fue y volvió (#464/#465), redirect_uri, scopes… Las sondas de blackbox detectan que Authelia responde, pero no que el flujo de login funciona. Este test lo comprueba justo después de desplegar.

Descartado: blue-green/canary con Argo Rollouts. Con el tráfico casi nulo del NAS, un análisis por umbral de tráfico no tiene sentido. (La tarea NASKS-24 (Blue-green deployments con Argo Rollouts) figura como Done, pero no está desplegado.)

## ⚙️ Contexto técnico

- Job con `argocd.argoproj.io/hook: PostSync` en las apps del núcleo (Authelia y Traefik como mínimo).
- El Job consulta el discovery OIDC y hace el flujo authorization code con un usuario de prueba y un cliente OIDC dedicado al test (curl o un script pequeño; Playwright si hace falta seguir el portal).
- El usuario de prueba vive en `AutheliaUsers`, sin grupos ni acceso a ninguna app real, y sus credenciales van selladas.
- Un hook fallido deja el sync en estado Failed, y la alerta de despliegues fallidos que ya existe avisa.
- El script del flujo debería poder reutilizarse en NASKS-167 (Test de login en CI con clúster efímero (solo núcleo)).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Un Job PostSync comprueba el discovery OIDC y un login completo con un usuario de prueba
- [ ] #2 Si el test falla, el sync de ArgoCD queda marcado como fallido y llega la alerta de despliegue fallido
- [ ] #3 El usuario y el cliente OIDC de prueba no tienen acceso a ninguna app real
<!-- AC:END -->
