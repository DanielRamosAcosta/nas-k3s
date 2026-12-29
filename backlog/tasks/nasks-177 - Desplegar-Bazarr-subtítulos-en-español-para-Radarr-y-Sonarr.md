---
id: NASKS-177
title: Desplegar Bazarr (subtítulos en español para Radarr y Sonarr)
status: Done
assignee: []
created_date: 2026-12-19 22:22
labels:
  - arr
  - media
  - new-service
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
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
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Bazarr desplegado en `arr`, config en `/data/bazarr`; solo Service, sin `PublicHost` ni Authelia, como el resto de `arr`
- [x] #2 Monta solo las bibliotecas de películas y series, en las mismas rutas que Radarr y Sonarr, sin acceso a los torrents
- [x] #3 Conectado a Radarr y Sonarr con las `apiKey` compartidas, sin resellarlas
- [x] #4 Perfil de idiomas «Español» (español, inglés de reserva) aplicado a todas las películas y series
- [x] #5 Al menos el proveedor OpenSubtitles con sus credenciales en un SealedSecret
- [x] #6 Subtítulos en español visibles en Jellyfin (Nicky, la aprendiz de bruja: «Spanish - SUBRIP - Externo»; Vikings T2 sigue en la cola de OpenSubtitles)
- [x] #7 Config mínima (solo lo que difiere de los defaults), declarada como objetos Kotlin
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [x] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
- Imagen `ghcr.io/hotio/bazarr:release-1.6.3` (como los *arr: uid 1000, `PGID` = media).
- **Config por variables:** Bazarr carga `config.yaml` con Dynaconf, que superpone `DYNACONF_<SECCIÓN>__<CLAVE>` en cada arranque. Comprobado en local con la imagen: `USE_SONARR`/`IP`/`PORT` se aplican (intenta conectar al Sonarr indicado) y `ENABLED_PROVIDERS=['opensubtitlescom']` llega como lista. La web y el YAML no lo muestran (Dynaconf guarda la clave en mayúsculas), pero es lo que usa. Así no hace falta plantilla ni init container.
- Radarr/Sonarr: `IP`/`PORT` desde `Radarr.api`/`Sonarr.api`, `APIKEY` desde las `apiKey` compartidas. OpenSubtitles: `DYNACONF_OPENSUBTITLESCOM__USERNAME/PASSWORD` desde `BazarrSecret`.
- Montajes: `AppData` en `/config`; `movies/library` y `tv/library` en `/data/movies/library` y `/data/tv/library`, las rutas que reportan Radarr y Sonarr. Sin torrents.
- **Exposición:** solo Service, como el resto de apps de `arr` (ninguna tiene IngressRoute). Cambia el AC #1 (sin `PublicHost` ni Authelia).
- **Tras desplegar (por la API de Bazarr, una vez):** crear el perfil de idiomas «Español» (español, inglés de reserva), fijarlo por defecto para series y películas y aplicarlo a lo existente. Los perfiles viven en su base de datos, no en `config.yaml`. Probar el proveedor OpenSubtitles desde Bazarr: sin `Api-Key` de consumidor no se pudieron probar las credenciales con curl.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- Desplegado en tres PRs: #532 (app), #533 (`ALLOWED_HOSTS` y perfil por defecto para lo nuevo), #534 (credenciales de opensubtitles.com selladas).
- Verificado el 20-12-2026 por la API de Bazarr: perfil «Español» (`es`, `en` de reserva; el latino se descarta, basta con `es`/`en`) asignado a las 39 series y 344 películas y por defecto para lo nuevo. OpenSubtitles.com descarga bien con las credenciales selladas: 20 subtítulos el primer día, `.srt` junto a los vídeos (p. ej. Kiki's Delivery Service, Sons of Anarchy T1).
- El plan gratuito de OpenSubtitles.com limita las descargas diarias (`DownloadLimitExceeded`, ~20/día). Quedan 1132 episodios y 147 películas en cola: la biblioteca existente tardará semanas en completarse. Vikings T2 (30 episodios) aún no tiene subtítulos por eso.
- Muchos subtítulos llegan en variante `hi` (para personas sordas); el perfil no la excluye.
<!-- SECTION:NOTES:END -->
