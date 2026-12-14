---
title: "Sondas sintéticas de blackbox sobre login y rutas críticas"
status: To Do
priority: 1
labels:
  - monitoring
  - reliability
  - alerting
parent:
references: []
dependencies: []
created_date: 2026-12-14 00:05
---

## Description

## 📌 TLDR

Usar el blackbox-exporter que ya tenemos para sondear cada minuto el login de Authelia y las rutas críticas a través de Traefik, con alerta si fallan.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: [[Renovate por tiers - servicios críticos sin automerge]], [[Sondas sintéticas de blackbox sobre login y rutas críticas]], [[Backup automático PreSync en apps con BBDD]], [[Smoke test PostSync de login OIDC]], [[Test de login en CI con clúster efímero (solo núcleo)]] y [[Shadow upgrade - probar la versión nueva sobre una copia de los datos]].

Hoy una rotura del auth se detecta cuando alguien intenta entrar. Con monitorización sintética se detecta en unos 2 minutos, sea por un upgrade, un cambio de config o la caída de un plugin (por ejemplo, Traefik que no descarga sus plugins tras un reboot).

## ⚙️ Contexto técnico

- Módulos de blackbox `http_2xx` con la Probe/scrape de VictoriaMetrics hacia:
  - El endpoint de discovery OIDC de Authelia (`/.well-known/openid-configuration`) y su portal de login.
  - Una ruta de cada app crítica expuesta, pasando por Traefik y no por el Service interno.
- Regla de alerta sobre `probe_success == 0` durante unos 2 minutos, por el canal de alertas que ya existe.
- Usar hostnames de ejemplo en la documentación pública; no escribir dominios reales.

## Acceptance Criteria

- [ ] #1 Blackbox sondea cada minuto el login y el discovery OIDC de Authelia
- [ ] #2 Hay una sonda por cada app expuesta crítica, a través de Traefik
- [ ] #3 Salta una alerta cuando una sonda falla más de unos 2 minutos seguidos

## Implementation Plan

## Implementation Notes
