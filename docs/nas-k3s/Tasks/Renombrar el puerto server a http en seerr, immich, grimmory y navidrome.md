---
title: "Renombrar el puerto server a http en seerr, immich, grimmory y navidrome"
status: In Progress
priority: 3
labels:
  - kotlin-migration-review
  - naming
parent:
references: []
created_date: 2026-11-29 20:20
---

## Description

## 📌 TLDR

Renombrar el puerto de contenedor `server` a `http` en seerr, immich, grimmory y navidrome. Los puertos se nombran por su papel (convención de Kubernetes) y estas apps sirven HTTP. El puerto del Service pasa de `<contenedor>-server` a `<contenedor>-http`.

## 🎯 Contexto funcional

Alineación de nombres para la migración a cdk8s, sin efecto funcional: los IngressRoutes y las probes apuntan por número.

## ⚙️ Contexto técnico

Se cambia `containerPort.new('server', …)` → `containerPort.new('http', …)` en el contenedor principal de cada app. sftpgo también tiene un puerto `server` (8080), pero queda fuera del alcance.

## Acceptance Criteria

- [ ] #1 El puerto del contenedor principal de las 4 apps se llama `http`, y el de su Service `<contenedor>-http`
- [ ] #2 Las 4 apps responden por su dominio después del despliegue

## Implementation Plan

## Implementation Notes
