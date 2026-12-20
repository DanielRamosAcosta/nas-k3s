---
title: "Desplegar Bazarr (subtítulos en español para Radarr y Sonarr)"
status: In Progress
priority: 2
labels:
  - arr
  - media
  - new-service
parent:
references: []
created_date: 2026-12-19 22:22
---

## Description

## 📌 TLDR

Desplegar Bazarr para que descargue subtítulos en español (castellano, con latino de reserva) de todo lo que gestionan Radarr y Sonarr.

## 🎯 Contexto funcional

El informe de `scripts/arr-library.py languages` (19-12-2026) dio 8 películas y 14 series con episodios sin audio en español: la temporada 2 de Vikings (francés/inglés), Steven Universe, Grey's Anatomy, anime en japonés… Radarr y Sonarr ya buscan versiones en español, pero muchas no existen dobladas. Bazarr deja al menos subtítulos en español junto al vídeo (`.srt`), y Jellyfin los detecta solos.

## ⚙️ Contexto técnico

- App nueva en `Namespace.ARR`, config en `AppData` (`/data/bazarr`), `PublicHost` detrás de Authelia: OIDC si Bazarr lo soporta, si no forward-auth.
- Monta solo `movies/library` y `tv/library`, en las mismas rutas que ven Radarr (`/data/movies/library`) y Sonarr (`/data/tv/library`), para que las rutas cuadren sin path mappings. Sin acceso a los torrents.
- Se conecta a Radarr y Sonarr con `Radarr.apiKey` / `Sonarr.apiKey` (cluster-wide, compartidas desde la PR #526), sin resellar.
- Proveedor OpenSubtitles.com: usuario y contraseña ya sellados (strict `arr/bazarr-sealed-secret`, ciphertexts en el scratchpad de la sesión del 19-12). La API REST exige una `Api-Key` de consumidor; Bazarr trae la suya, así que solo hacen falta las credenciales. No se pudieron probar con curl sin `Api-Key`; se prueban desde Bazarr.
- Config mínima y declarada como objetos Kotlin (ver memoria «config como objetos Kotlin»). Hay que investigar cómo guarda Bazarr su config (`config.yaml` que la propia app reescribe) para decidir entre plantilla renderizada y configuración por su API.

## Acceptance Criteria

- [ ] #1 Bazarr desplegado en `arr`, config en `/data/bazarr` y accesible por `PublicHost` detrás de Authelia
- [ ] #2 Monta solo las bibliotecas de películas y series, en las mismas rutas que Radarr y Sonarr, sin acceso a los torrents
- [ ] #3 Conectado a Radarr y Sonarr con las `apiKey` compartidas, sin resellarlas
- [ ] #4 Perfil de idiomas castellano (y latino de reserva) aplicado a todas las películas y series
- [ ] #5 Al menos el proveedor OpenSubtitles con sus credenciales en un SealedSecret
- [ ] #6 Subtítulos en español visibles en Jellyfin en un título del informe sin audio en español (p. ej. Vikings T2)
- [ ] #7 Config mínima (solo lo que difiere de los defaults), declarada como objetos Kotlin

## Definition of Done

- [ ] #1 desplegar con /deploy

## Implementation Plan

Código en la rama `bazarr`, sin commitear, para revisión del usuario.

- Imagen `ghcr.io/hotio/bazarr:release-1.6.3` (como los *arr: uid 1000, `PGID` = media).
- **Config por variables:** Bazarr carga `config.yaml` con Dynaconf, que superpone `DYNACONF_<SECCIÓN>__<CLAVE>` en cada arranque. Comprobado en local con la imagen: `USE_SONARR`/`IP`/`PORT` se aplican (intenta conectar al Sonarr indicado) y `ENABLED_PROVIDERS=['opensubtitlescom']` llega como lista. La web y el YAML no lo muestran (Dynaconf guarda la clave en mayúsculas), pero es lo que usa. Así no hace falta plantilla ni init container.
- Radarr/Sonarr: `IP`/`PORT` desde `Radarr.api`/`Sonarr.api`, `APIKEY` desde las `apiKey` compartidas. OpenSubtitles: `DYNACONF_OPENSUBTITLESCOM__USERNAME/PASSWORD` desde `BazarrSecret`.
- Montajes: `AppData` en `/config`; `movies/library` y `tv/library` en `/data/movies/library` y `/data/tv/library`, las rutas que reportan Radarr y Sonarr. Sin torrents.
- **Exposición:** solo Service, como el resto de apps de `arr` (ninguna tiene IngressRoute). Cambia el AC #1 (sin `PublicHost` ni Authelia): pendiente de confirmar con el usuario.
- **Tras desplegar (por la API de Bazarr, una vez):** crear el perfil de idiomas «Español» (castellano, latino de reserva), fijarlo por defecto para series y películas y aplicarlo a lo existente. Los perfiles viven en su base de datos, no en `config.yaml`. Probar el proveedor OpenSubtitles desde Bazarr: sin `Api-Key` de consumidor no se pudieron probar las credenciales con curl.

## Implementation Notes

