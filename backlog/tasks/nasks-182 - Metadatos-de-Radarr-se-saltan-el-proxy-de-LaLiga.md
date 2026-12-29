---
id: NASKS-182
title: Metadatos de Radarr se saltan el proxy de LaLiga
status: Done
assignee: []
created_date: 2026-12-20 18:30
labels:
  - laliga
  - radarr
  - networking
dependencies: []
references:
  - src/main/kotlin/namespaces/arr/laligaproxy/LaligaProxy.kt
  - https://github.com/dotnet/runtime/blob/main/src/libraries/System.Net.WebProxy/src/System/Net/WebProxy.cs
  - https://github.com/Radarr/Radarr/blob/develop/src/NzbDrone.Common/Http/Proxy/HttpProxySettings.cs
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Durante los bloqueos de LaLiga, Radarr no puede dar de alta ni refrescar películas: sus peticiones a `api.radarr.video` se saltan `laliga-proxy` por una entrada de su lista de bypass y salen en directo hacia una IP bloqueada.

## 🎯 Contexto funcional

El 20-12-2026, con un partido en curso, una petición de Wildwood desde Seerr acabó en `FAILED`: Seerr dio timeout a los 10 s esperando a Radarr. `laliga-proxy` estaba en modo VPN desde las 15:17 («¡hay futbol!»), así que la petición debería haber salido por gluetun.

## ⚙️ Contexto técnico

- Radarr tiene el proxy configurado en su BD (Ajustes > General, no en git): `laliga-proxy.arr.svc.cluster.local:8888`, bypass `radarr,sonarr,lidarr,prowlarr,*.svc.cluster.local`.
- Radarr pasa esas entradas a `System.Net.WebProxy.BypassList`, que las trata como **regex sin anclar** contra `"<scheme>://<host>"`. `radarr` coincide con `https://api.radarr.video` → bypass → salida directa a `188.114.96.5` (bloqueada) → `SkyHookProxy.GetMovieInfo` se cuelga 100 s.
- Reproducido: `GET /api/v3/movie/lookup/tmdb?tmdbId=791523` en Radarr → 500 en 100 s; la misma URL con `curl -x laliga-proxy:8888` → 200 en 1,3 s.
- Arreglo: bypass `prowlarr,*.svc.cluster.local` (Radarr solo habla en interno con `http://prowlarr:9696` y con Deluge/norznab por `*.svc.cluster.local`).
- Sonarr y Lidarr no usaban el proxy. Sus metadatos (`skyhook.sonarr.tv`, `api.lidarr.audio`) no estaban bloqueados, pero `*.servarr.com` (actualizaciones y avisos de los tres) sí (188.114.96–97.5).
- Fuera de alcance, para valorar: la config de proxy y `allowedHosts` de los *arr vive en su BD, no en git.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 El bypass del proxy de Radarr ya no incluye entradas que coincidan con hosts externos (`radarr`, `sonarr`, `lidarr`)
- [x] #2 Con LaLiga bloqueando, una búsqueda de metadatos desde Radarr responde en segundos pasando por `laliga-proxy`
- [x] #3 Wildwood se da de alta en Radarr desde Seerr
- [x] #4 Sonarr y Lidarr usan `laliga-proxy` con el mismo bypass que Radarr y siguen accesibles para Seerr, Bazarr, Prowlarr y Scraparr
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- 20-12-2026, durante el bloqueo: bypass cambiado por la API (`PUT /api/v3/config/host`) a `prowlarr,*.svc.cluster.local`. Radarr lo aplica sin reiniciar.
- Lookup de TMDB 791523 desde Radarr: antes 500 en 100 s, después 200 en 1,9 s.
- `testall` de clientes de descarga (Deluge) e indexers (Prowlarr y norznab): todos válidos.
- Sonarr y Lidarr: proxy `laliga-proxy:8888` con bypass `prowlarr,*.svc.cluster.local`. Su `PUT /config/host` daba 400 porque `AllowedHosts` estaba vacío (obligatorio con `disabledForLocalAddresses`); se rellenó como en Radarr: `<app>,<app>.arr,<app>.arr.svc,<app>.arr.svc.cluster.local`.
- Verificado: `testall` de Sonarr OK (Deluge + 6 indexers), lookups de serie y artista OK, `/ping` 200 desde Seerr, Bazarr, Prowlarr y Scraparr por `<app>.arr` y `<app>.arr.svc.cluster.local`.
<!-- SECTION:NOTES:END -->
