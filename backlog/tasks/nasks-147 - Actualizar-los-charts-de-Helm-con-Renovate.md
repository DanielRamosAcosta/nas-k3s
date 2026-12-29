---
id: NASKS-147
title: Actualizar los charts de Helm con Renovate
status: To Do
assignee: []
created_date: '2026-12-13T12:00:00Z'
updated_date: '2026-12-29T23:28:49Z'
field_updated_at:
  content: '2026-12-29T23:28:49.815Z'
labels:
  - renovate
  - system
dependencies: []
references:
  - doc-9
  - NASKS-15
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Renovate no actualiza los charts de Helm vendorizados (Traefik, Argo CD, Sealed Secrets, Reloader, CrowdSec), ni por tanto sus imágenes. Configurar un manager que lea `chartfile.yaml` y abra PRs con la versión nueva.

## 🎯 Contexto funcional

Todas las imágenes de `lib/versions.json` las mantiene Renovate, pero las que vienen de charts (`argocd`, `crowdsec`, `reloader`, `traefik`, `sealed-secrets-controller`) solo se actualizan cuando alguien sube el chart a mano. El historial de `chartfile.yaml` confirma que todos los bumps de charts han sido manuales. Son justo los componentes de seguridad y de red del clúster.

## ⚙️ Contexto técnico

- Renovate no tiene manager para el `chartfile.yaml` de Tanka (`helmv3` solo mira `Chart.yaml`/`requirements.yaml`), así que hace falta un `customManagers` de tipo regex sobre `chartfile.yaml` (`requires[].chart` + `version`) con `datasourceTemplate: helm` y el `registryUrl` sacado de `repositories[]`.
- `charts/` está en `.gitignore` y CI hace `tk tool charts vendor`, así que la PR solo necesita cambiar `chartfile.yaml`; el render en CI valida que el chart nuevo compila.
- Los charts suben versiones mayores con cambios de values: agrupar por chart, sin automerge, y revisar el diff de manifests de cada PR.
- De paso, revisar las carencias vistas en la auditoría: `ghcr.io/hotio/prowlarr` fuera de la regla de versionado de hotio y las imágenes con tag de commit fuera de la regla `loose`.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Renovate abre PRs cuando sale una versión nueva de cualquiera de los 5 charts de `chartfile.yaml`
- [ ] #2 Las PRs pasan CI (vendor + export) y su diff de manifests es revisable
- [ ] #3 prowlarr y las imágenes con tag de commit quedan cubiertas por las reglas de versionado correctas
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @claude
created: 2026-12-29T23:28:49Z

---

Revisión del 2026-12-29: casi lista. Renovate ya abre PRs de los charts desde Versions.kt (#522 y #587 de Traefik, #569 y #583 de Argo CD) y pasan el CI.

Falta: añadir `ghcr.io/hotio/prowlarr` a la regla de versionado de hotio en renovate.json (solo están sonarr, radarr y lidarr) y revisar si las demás imágenes con tag de commit, como `laliga-proxy`, deben entrar en la regla `loose`.

---
<!-- COMMENTS:END -->
