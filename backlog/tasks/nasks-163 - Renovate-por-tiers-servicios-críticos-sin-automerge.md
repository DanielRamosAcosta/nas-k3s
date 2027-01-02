---
id: NASKS-163
title: Renovate por tiers - servicios críticos sin automerge
status: In Progress
assignee: []
created_date: '2026-12-14T00:05:00Z'
updated_date: '2027-01-02T00:35:38Z'
field_updated_at:
  status: '2027-01-02T00:11:03.830Z'
  content: '2027-01-02T00:35:38.856Z'
labels:
  - renovate
  - reliability
  - infrastructure
dependencies: []
priority: high
workflow_history:
  - at: '2027-01-02T00:11:03Z'
    from: To Do
    status: In Progress
  - at: '2027-01-02T00:25:55Z'
    checked: {ac: [1, 2, 4]}
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Tratar en Renovate los servicios críticos (auth, ingress, BBDD, GitOps) con reglas más estrictas que el resto: nada de automerge, esperar unos días tras cada release y separar las majors. Authelia es la excepción: conserva el automerge de patch, con una espera de 3 días.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: NASKS-163 (Renovate por tiers - servicios críticos sin automerge), NASKS-166 (Sondas sintéticas de blackbox sobre login y rutas críticas), NASKS-162 (Backup automático PreSync en apps con BBDD), NASKS-165 (Smoke test PostSync de login OIDC), NASKS-167 (Test de login en CI con clúster efímero (solo núcleo)) y NASKS-164 (Shadow upgrade - probar la versión nueva sobre una copia de los datos).

Hoy Renovate fusiona solo los updates de digest y patch de **todo**, Authelia y Traefik incluidos. Un patch de un servicio crítico que salga roto deja sin login o sin ingress a todo el NAS. Las empresas separan los servicios por tiers: los críticos tienen otra cadencia y siempre los revisa una persona. De todas las medidas, esta es la más barata y la que más impacto tiene.

**Excepción de Authelia:** sus parches de seguridad no deben depender de una fusión manual. La 4.39.20, que corrige CVE-2026-48794 y CVE-2026-47203, salió el 2026-05-26 y no se desplegó hasta el 2026-06-26, cuando aún no había automerge. La espera de 3 días deja margen para que se retire una versión rota.

## ⚙️ Contexto técnico

- `packageRules` en `renovate.json` con un grupo para los servicios críticos: imágenes de Authelia, Traefik, Postgres, Crowdsec y ArgoCD, y los charts de ArgoCD, Crowdsec, Traefik y SealedSecrets.
- En ese grupo, salvo los patch de Authelia: `automerge: false`, `minimumReleaseAge` de unos 7 días, y las majors en PR aparte (`separateMajorMinor`) con su etiqueta (`labels`).
- Para los patch de Authelia: `automerge: true` y `minimumReleaseAge` de 3 días, en una regla posterior a la del grupo (en `packageRules` gana la última que coincide). Sus minor y major siguen las reglas del grupo.
- Las reglas tienen que valer tanto para los manifiestos actuales como para `versions/Versions.kt` de la migración a Kotlin (rama `try-cdk8s`), cuyo `renovate.json` ya tiene sus propios `customManagers`.
- Opcional: un agente que lea las release notes de las PRs de críticos y señale los breaking changes.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 La lista de servicios críticos está escrita explícitamente en la config de Renovate (Authelia, Traefik, Postgres, Crowdsec, ArgoCD, SealedSecrets y sus charts)
- [x] #2 Los críticos no se fusionan solos en ningún tipo de update (tampoco digest ni patch), salvo los patch de Authelia
- [ ] #3 Las PRs de los críticos esperan un minimumReleaseAge (unos 7 días) antes de abrirse, salvo los patch de Authelia
- [x] #4 Las majors de los críticos van en una PR aparte y etiquetada
- [ ] #5 Los patch de Authelia se fusionan solos si pasa el CI, con un minimumReleaseAge de 3 días
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Además de los críticos, todo lo que se fusiona solo espera ahora 3 días. Renovate no conoce la fecha de las imágenes de GHCR, Quay, lscr.io, registry.k8s.io y dock.mau.dev, ni la de las de Docker Hub con más de 1000 etiquetas: esas abren la PR sin espera y se fusionan a mano. Le pasa a Postgres, así que el criterio 3 no se puede cumplir para él. Las fechas de Authelia se leen de Docker Hub, que publica las mismas versiones. Probado con Renovate en local simulando versiones antiguas; falta verlo en el Renovate alojado.

Fusionado el 2-1-2027 (PR #689). El Renovate alojado ya lo aplica: retiene argo-cd 10.21.2 por no tener 7 días. Falta ver un parche de Authelia fusionarse solo (criterio 5).
<!-- SECTION:NOTES:END -->
