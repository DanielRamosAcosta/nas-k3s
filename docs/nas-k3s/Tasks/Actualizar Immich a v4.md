---
title: "Actualizar Immich a v4"
status: In Progress
priority: 2
labels:
  - upgrades
  - immich
  - postgres
parent:
references:
  - https://immich.app/blog/v4-migration
  - https://github.com/immich-app/immich/releases/tag/v4.0.0
  - https://github.com/immich-app/immich/releases/tag/v4.0.1
  - https://github.com/immich-app/immich/issues/34314
created_date: 2026-12-22 18:30
---

## Description

## 📌 TLDR

Subir Immich (servidor y machine-learning) de la v3.4.3 a la v4.0.1, manteniendo el login solo por Authelia y protegiendo el primer arranque, que convierte los embeddings.

## 🎯 Contexto funcional

La v4 no trae migraciones destructivas para nuestra instancia, pero sí defaults nuevos (passkeys activadas) y no admite downgrade: volver a la v3 exige restaurar el dump. La PR #531 de Renovate solo sube el servidor, así que esta tarea la sustituye.

## ⚙️ Contexto técnico

- **Migraciones SQL**: 13, casi todo columnas nuevas, un índice y una tabla.
- **Embeddings**: al arrancar, `smart_search` y `face_search` (unos 2,1 GB) pasan de `vector` a `halfvec` y se rehacen los índices. En la 4.0.0 fallaba con valores fuera de rango; la 4.0.1 lo corrige y aquí hay 0 valores así.
- **Arranque**: margen de 30 minutos para que el kubelet no mate el pod a mitad de la conversión, y `Recreate` para que la v3 no escriba mientras migra la v4.
- **Configuración por capas**: los ajustes guardados en la BD vuelven a aplicarse aunque haya fichero. Aquí no existe la clave `system-config`, así que no reaparece nada antiguo.
- **Passkeys**: activadas por defecto en v4; se desactivan porque se saltarían Authelia.
- **Modelo CLIP**: cambia el default, pero una migración fija el actual (`ViT-B-32__openai`) en las instancias existentes. Los modelos ML pasan a la revisión `v2` y se descargan al usarse.
- **Postgres**: 17.6 con VectorChord 0.4.3 cumple el mínimo (0.4); no se toca.
- **`IMMICH_HOST`**: sobra; el arranque del servidor de métricas es idéntico en 3.4.3 y 4.0.1.
- **`/cache`**: montaje nuevo recomendado, en `/data/immich/cache` (SSD).
- **Riesgo abierto**: immich-app/immich#34314, trabajos que fallan tras subir a v4, sin causa confirmada.

## Acceptance Criteria

- [ ] #1 Servidor y machine-learning corren la v4.0.1
- [ ] #2 Hay un backup de la BD de Immich hecho justo antes de desplegar
- [ ] #3 La conversión de embeddings termina sin errores ni reinicios del pod
- [ ] #4 El login sigue siendo solo por Authelia (passkeys desactivadas) y funciona en web y móvil
- [ ] #5 Miniaturas, búsqueda inteligente, caras y subida funcionan, sin fallos nuevos en las colas
- [ ] #6 Las métricas de Immich se siguen recogiendo sin `IMMICH_HOST`

## Implementation Plan

1. Preparar la PR con las dos imágenes, passkeys desactivadas, `Recreate`, margen de arranque, `/cache` y sin `IMMICH_HOST`.
2. Comprobar que los móviles tienen la app v3 o v4 y apuntar los fallos actuales de las colas.
3. Lanzar un backup ad-hoc de Postgres y verificar el dump de Immich.
4. Fusionar y seguir en Loki las migraciones y la conversión de embeddings.
5. Verificar login, miniaturas, búsqueda, caras, subida, colas y métricas.

## Implementation Notes
