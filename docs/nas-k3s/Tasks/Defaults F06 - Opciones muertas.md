---
title: "Defaults F06 - Opciones muertas"
status: To Do
priority: 3
labels: [defaults]
parent: "[[Aplicar la auditoría de defaults por fases]]"
dependencies: ["[[Defaults F05 - Opciones redundantes con reinicio]]"]
references: ["[[Auditoría de configuración frente a los defaults]]"]
created_date: 2026-12-08 14:30
ordinal: 6
---

## Description

## 📌 TLDR

Quitar las opciones C (no las lee la versión actual o no tienen efecto), una PR por servicio.

## 🎯 Contexto funcional

Varias necesitan una prueba propia porque tocan funciones concretas o borran Secrets.

## ⚙️ Contexto técnico

- crowdsec: `MAXMIND_*`, `crowdsec-maxmind-sealed-secret` y claves, `agent.persistentVolume.data` (ArgoCD poda el Secret).
- navidrome: `ND_SPOTIFY_ID/SECRET` (la app ya avisa que las ignora).
- synapse: `data_directory`, `msc3202_device_masquerading`, `form_secret_path` (+ emptyDir `/data` si está vacío).
- couchdb: `require_valid_user`, `[httpd] enable_cors` — probar Obsidian LiveSync.
- loki: `fsGroup` (comprobar owner uid 10001 del hostPath) y bloques comentados. grafana: `maxLines` del DS VictoriaMetrics.
- argocd `redisSecretInit`; traefik `readTimeout` de `web`.
- wger `WGER_INSTANCE`; minecraft-backup `RESTIC_HOSTNAME`→`RESTIC_HOST`.
- `$schema` en configs renderizados (beets, sftpgo), beets `convert.ffmpeg`, comentario de tor-proxy.
- jellyfin: `supplementalGroups`/`fsGroup` — probar transcodificación por hardware.

## Acceptance Criteria

- [ ] #1 Una PR por servicio desplegada y probada
- [ ] #2 LiveSync de Obsidian y transcodificación HW de Jellyfin verificadas
- [ ] #3 Secrets eliminados podados por ArgoCD sin afectar a otras apps
- [ ] #4 Pods afectados Ready y sin errores nuevos en Loki tras cada despliegue
- [ ] #5 Hallazgos marcados como aplicados/descartados en el informe de auditoría

## Implementation Plan

## Implementation Notes
