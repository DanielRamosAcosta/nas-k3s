---
id: NASKS-197
title: Recyclarr - el idioma manda sobre la calidad
status: In Progress
assignee: []
created_date: '2026-12-26T00:21:00Z'
updated_date: '2026-12-29T23:28:49Z'
field_updated_at:
  content: '2026-12-29T23:28:49.896Z'
labels:
  - arr
  - recyclarr
dependencies: []
references:
  - >-
    https://github.com/trash-guides/guides/blob/master/docs/Radarr/Tips/Merge-quality.md
  - >-
    https://github.com/recyclarr/wiki/blob/master/docs/reference/configuration/quality-profiles.mdx
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Que Radarr y Sonarr elijan primero por idioma (castellano > latino > inglés) y solo después por resolución, para que una copia en inglés nunca reemplace a una en español.

## 🎯 Contexto funcional

El #529 aceptó el inglés «cuando no hay español», pero la calidad seguía mandando. Desde el 20-12-2026 entraron 45 películas sin español, y 18 de ellas reemplazaron a una copia que Radarr tenía como española (cuatro de Harry Potter, Interstellar, El retorno del rey…).

La norma acordada:

1. El idioma manda: castellano, luego latino, luego inglés, aunque la copia española tenga menos calidad.
2. Si solo hay inglés, se descarga; si después aparece en español, la reemplaza.
3. A igual idioma, gana la de más resolución.
4. Lo que no tenga español ni inglés no entra.

## ⚙️ Contexto técnico

- Radarr y Sonarr comparan primero la calidad y solo desempatan con la puntuación. Con todas las calidades en un único grupo empatan, y decide la puntuación.
- La puntuación del idioma tiene que separar más que la de la resolución.
- `propers_and_repacks: do_not_prefer`: la revisión se compara antes que la puntuación, así que un PROPER inglés se saltaría la norma.
- `quality_sort: bottom`: las calidades que no se listan (remux) quedan por encima del grupo. Hoy quedan por debajo y cualquier copia normal reemplaza a los 28 remux en español.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Una copia en español no se reemplaza nunca por una en inglés, tampoco si es un remux o si la inglesa es PROPER
- [ ] #2 Una copia en inglés se reemplaza por una en español, aunque tenga menos calidad
- [ ] #3 A igual idioma gana la de más resolución
- [ ] #4 Lo que no tenga español ni inglés se rechaza
- [ ] #5 Las películas cuyo vídeo en inglés se guarda para cruzar audio quedan sin monitorizar en Radarr antes de desplegar
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Recyclarr: calidades en un grupo, formatos de resolución y formatos de idioma excluyentes.
2. synth, spotless, detekt/test y golden master (solo diff en `recyclarr`).
3. Desmonitorizar en Radarr las películas pendientes de cruzar audio.
4. Desplegar, sincronizar y comprobar la norma con búsquedas que no descargan nada.
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @claude
created: 2026-12-29T23:28:49Z

---

Revisión del 2026-12-29: casi lista. Las reglas están desplegadas desde el 2026-12-26 (#580).

Falta: confirmar con descargas reales que una copia en español no se reemplaza por una en inglés y que lo contrario sí ocurre, y comprobar que las películas pendientes de cruzar audio quedaron sin monitorizar en Radarr.

---
<!-- COMMENTS:END -->
