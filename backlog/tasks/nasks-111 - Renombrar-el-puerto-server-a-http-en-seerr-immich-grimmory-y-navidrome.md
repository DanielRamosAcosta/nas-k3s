---
id: NASKS-111
title: Renombrar el puerto server a http en seerr, immich, grimmory y navidrome
status: Done
assignee: []
created_date: 2026-11-29 20:20
labels:
  - kotlin-migration-review
  - naming
dependencies: []
priority: low
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Renombrar el puerto de contenedor `server` a `http` en seerr, immich, grimmory y navidrome. Los puertos se nombran por su papel (convención de Kubernetes) y estas apps sirven HTTP. El puerto del Service pasa de `<contenedor>-server` a `<contenedor>-http`.

## 🎯 Contexto funcional

Alineación de nombres para la migración a cdk8s, sin efecto funcional: los IngressRoutes y las probes apuntan por número.

## ⚙️ Contexto técnico

Se cambia `containerPort.new('server', …)` → `containerPort.new('http', …)` en el contenedor principal de cada app. Ampliado después a sftpgo (puerto `server` → `http` y orden de `volumes`).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El puerto del contenedor principal de las 4 apps se llama `http`, y el de su Service `<contenedor>-http`
- [x] #2 Las 4 apps responden por su dominio después del despliegue
- [x] #3 sftpgo: puerto `server` (8080) → `http` (Service `sftpgo-http`/`sftpgo-metrics`) y `volumes` en el mismo orden que sus `volumeMounts` (hostPath `sftpgo` y después ConfigMap `sftpgo-json`); `cloud.` responde y Prometheus sigue recogiendo `:9219`
<!-- AC:END -->
