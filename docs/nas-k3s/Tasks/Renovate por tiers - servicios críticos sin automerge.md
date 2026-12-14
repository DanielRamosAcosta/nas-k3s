---
title: "Renovate por tiers - servicios críticos sin automerge"
status: To Do
priority: 1
labels:
  - renovate
  - reliability
  - infrastructure
parent:
references: []
dependencies: []
created_date: 2026-12-14 00:05
---

## Description

## 📌 TLDR

Tratar en Renovate los servicios críticos (auth, ingress, BBDD, GitOps) con reglas más estrictas que el resto: nada de automerge, esperar unos días tras cada release y separar las majors.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: [[Renovate por tiers - servicios críticos sin automerge]], [[Sondas sintéticas de blackbox sobre login y rutas críticas]], [[Backup automático PreSync en apps con BBDD]], [[Smoke test PostSync de login OIDC]], [[Test de login en CI con clúster efímero (solo núcleo)]] y [[Shadow upgrade - probar la versión nueva sobre una copia de los datos]].

Hoy Renovate fusiona solo los updates de digest y patch de **todo**, Authelia y Traefik incluidos. Un patch de un servicio crítico que salga roto deja sin login o sin ingress a todo el NAS. Las empresas separan los servicios por tiers: los críticos tienen otra cadencia y siempre los revisa una persona. De todas las medidas, esta es la más barata y la que más impacto tiene.

## ⚙️ Contexto técnico

- `packageRules` en `renovate.json` con un grupo para los servicios críticos: imágenes de Authelia, Traefik, Postgres, Crowdsec y ArgoCD, y los charts de ArgoCD, Crowdsec, Traefik y SealedSecrets.
- En ese grupo: `automerge: false`, `minimumReleaseAge` de unos 7 días, y las majors en PR aparte (`separateMajorMinor`) con su etiqueta (`labels`).
- Las reglas tienen que valer tanto para los manifiestos actuales como para `versions/Versions.kt` de la migración a Kotlin (rama `try-cdk8s`), cuyo `renovate.json` ya tiene sus propios `customManagers`.
- Opcional: un agente que lea las release notes de las PRs de críticos y señale los breaking changes.

## Acceptance Criteria

- [ ] #1 La lista de servicios críticos está escrita explícitamente en la config de Renovate (Authelia, Traefik, Postgres, Crowdsec, ArgoCD, SealedSecrets y sus charts)
- [ ] #2 Los críticos no se fusionan solos en ningún tipo de update (tampoco digest ni patch)
- [ ] #3 Las PRs de los críticos esperan un minimumReleaseAge (unos 7 días) antes de abrirse
- [ ] #4 Las majors de los críticos van en una PR aparte y etiquetada

## Implementation Plan

## Implementation Notes
