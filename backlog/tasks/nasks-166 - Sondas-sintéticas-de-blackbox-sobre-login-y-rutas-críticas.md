---
id: NASKS-166
title: Sondas sintéticas de blackbox sobre login y rutas críticas
status: To Do
assignee: []
created_date: 2026-12-14 00:05
labels:
  - monitoring
  - reliability
  - alerting
dependencies: []
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Usar el blackbox-exporter que ya tenemos para sondear cada minuto el login de Authelia y las rutas críticas a través de Traefik, con alerta si fallan.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: NASKS-163 (Renovate por tiers - servicios críticos sin automerge), NASKS-166 (Sondas sintéticas de blackbox sobre login y rutas críticas), NASKS-162 (Backup automático PreSync en apps con BBDD), NASKS-165 (Smoke test PostSync de login OIDC), NASKS-167 (Test de login en CI con clúster efímero (solo núcleo)) y NASKS-164 (Shadow upgrade - probar la versión nueva sobre una copia de los datos).

Hoy una rotura del auth se detecta cuando alguien intenta entrar. Con monitorización sintética se detecta en unos 2 minutos, sea por un upgrade, un cambio de config o la caída de un plugin (por ejemplo, Traefik que no descarga sus plugins tras un reboot).

## ⚙️ Contexto técnico

- Módulos de blackbox `http_2xx` con la Probe/scrape de VictoriaMetrics hacia:
  - El endpoint de discovery OIDC de Authelia (`/.well-known/openid-configuration`) y su portal de login.
  - Una ruta de cada app crítica expuesta, pasando por Traefik y no por el Service interno.
- Regla de alerta sobre `probe_success == 0` durante unos 2 minutos, por el canal de alertas que ya existe.
- Usar hostnames de ejemplo en la documentación pública; no escribir dominios reales.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Blackbox sondea cada minuto el login y el discovery OIDC de Authelia
- [ ] #2 Hay una sonda por cada app expuesta crítica, a través de Traefik
- [ ] #3 Salta una alerta cuando una sonda falla más de unos 2 minutos seguidos
<!-- AC:END -->
