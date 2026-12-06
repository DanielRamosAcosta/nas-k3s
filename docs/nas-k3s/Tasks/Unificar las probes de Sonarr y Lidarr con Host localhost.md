---
title: "Unificar las probes de Sonarr y Lidarr con Host localhost"
status: In Progress
priority: 3
labels: [arr, probes]
parent:
references: ["#365"]
created_date: 2026-12-06 22:50
---

## Description

## 📌 TLDR

Sonarr y Lidarr envían `Host: localhost` en sus probes `/ping`, como ya hacen Radarr y Prowlarr (#365).

## 🎯 Contexto funcional

Allowed Hosts (obligatorio en Radarr 7/Prowlarr 2.7 con la autenticación desactivada para direcciones locales) rechaza las sondas del kubelet, que llegan con la IP del pod. Sonarr y Lidarr comparten código con ellos, así que una actualización puede exigir lo mismo y dejarlos sin probes. Enviar la cabecera desde ya no tiene coste.

## ⚙️ Contexto técnico

`u.probes.http('/ping', <puerto>, host='localhost')` en `lib/arr/sonarr/sonarr.libsonnet` (8989) y `lib/arr/lidarr/lidarr.libsonnet` (8686).

## Acceptance Criteria

- [ ] #1 Las probes de Sonarr y Lidarr envían `Host: localhost`
- [ ] #2 Ambos pods siguen Ready tras el despliegue

## Implementation Plan

## Implementation Notes
