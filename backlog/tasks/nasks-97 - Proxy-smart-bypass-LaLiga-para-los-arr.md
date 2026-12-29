---
id: NASKS-97
title: Proxy smart bypass LaLiga para los arr
status: Done
assignee: []
created_date: '2026-10-12T12:38:00Z'
updated_date: '2026-12-29T23:28:49Z'
field_updated_at:
  content: '2026-12-29T23:28:49.314Z'
  status: '2026-12-29T23:28:49.314Z'
labels:
  - arr
  - networking
  - laliga
  - proxy
dependencies: []
references:
  - https://hayahora.futbol/
  - https://hayahora.futbol/estado/data.json
  - https://github.com/jmalarcon/SiFutbolNoCF
priority: medium
workflow_history:
  - at: '2026-12-29T23:28:49Z'
    checked: {ac: [1, 2, 3, 5, 6, 7]}
  - at: '2026-12-29T23:28:49Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Proxy HTTP(S) forward para los *arr que por defecto deja salir el tráfico directo (máxima velocidad) y, cuando detecta que LaLiga está bloqueando las IPs de Cloudflare relevantes, conmuta el upstream al proxy de gluetun (VPN) para esquivar el bloqueo. Doble disparador: señal de la API de `hayahora.futbol` + circuit breaker por códigos de respuesta HTTP. Recuperación automática al despejarse.

## 🎯 Contexto funcional

Durante los partidos de fútbol, LaLiga fuerza a los ISPs a bloquear **por IP de destino** rangos de Cloudflare para tumbar streams pirata. De rebote cae `api.radarr.video` (metadatos SkyHook/TMDb), alojado en el rango `188.114.96.0/24`, y en Radarr "no cargan las búsquedas" al añadir pelis nuevas. El síntoma es recurrente y se resuelve solo al acabar el fútbol, pero mientras dura deja los *arr parcialmente inoperativos. Ver memoria `laliga-cloudflare-ip-block-radarr-search`.

Meter todo el tráfico de los *arr permanentemente por la VPN no interesa (penaliza velocidad y es innecesario el 95% del tiempo). La idea es un proxy que esté en medio y **solo** desvíe por gluetun cuando de verdad hay bloqueo, volviendo a directo en cuanto pasa.

## ⚙️ Contexto técnico

**Topología:** los *arr apuntan `HTTP_PROXY`/`HTTPS_PROXY`/`NO_PROXY` al nuevo proxy (patrón ya usado — está comentado en `lib/arr/norznab/norznab.libsonnet:36`). El proxy decide dinámicamente:
- **cerrado (normal):** passthrough directo, salida por la red del NAS.
- **abierto (bloqueo):** encadena el upstream al HTTP proxy de gluetun en `gluetun.system.svc.cluster.local:8888` (ya desplegado, ProtonVPN, `lib/system/gluetun/gluetun.libsonnet`).

**Disparador A — API de hayahora.futbol:** el NAS sale por **Vodafone**, así que se sondea la lista de Vodafone (`https://hayahora.futbol/estado/blocked-vodafone.txt` — una IP por línea, vacío = sin bloqueos; o `data.json` con `isp:"Vodafone"` y `stateChanges[].state`). Si aparece bloqueado el rango `188.114.96.0/24` (IPs de `api.radarr.video`) → abrir. Sondeo a intervalos razonables (evitar martillear la API; SiFutbolNoCF usa intervalos "inteligentes" según hora/partido). API documentada en memoria `hayahora-futbol-api-endpoints`.

**Disparador B — circuit breaker por status HTTP:** el proxy observa las respuestas (timeouts/5xx/403) y, al superar un umbral configurable en una ventana temporal, abre el circuito aunque la API aún no marque el bloqueo (reacciona antes, y cubre bloqueos no reflejados en hayahora). Half-open: sonda periódica directa; si recupera, cierra.

**Alcance del routing (a decidir en el plan):** objetivo preferido = desviar por gluetun **solo los dominios afectados** (`api.radarr.video` y similares de Cloudflare), no todo el tráfico del *arr, para no cargar la VPN innecesariamente.

**Implementación (a evaluar en el plan):** opción A = proxy existente con scripting (p. ej. mitmproxy + addon en Python, que da acceso a status codes y permite reescribir upstream por request); opción B = pequeño servicio propio. Preferir algo mantenible y observable sobre reinventar un proxy.

**Despliegue:** namespace `arr`, módulo `.libsonnet` nuevo siguiendo el patrón del repo (Deployment + Service + ConfigMap), versión en `versions.json`, `u.labelApp()` para que ArgoCD y Reloader lo recojan.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Proxy HTTP(S) forward desplegado en `arr`, con los *arr (Radarr/Prowlarr/Sonarr/Lidarr) apuntando su `HTTP_PROXY`/`HTTPS_PROXY` a él.
- [x] #2 Estado por defecto = passthrough directo (sin VPN).
- [x] #3 Disparador A: sondeo periódico de la lista de Vodafone de hayahora.futbol; si las IPs de Cloudflare relevantes (`188.114.96.0/24` / `api.radarr.video`) están bloqueadas, conmuta el upstream a gluetun.
- [ ] #4 Disparador B: circuit breaker por códigos HTTP; al superar un umbral configurable de errores en una ventana, abre el circuito y enruta por gluetun aunque la API no lo marque aún.
- [x] #5 Recuperación automática: con API limpia y/o sondeo half-open con éxito, cierra el circuito y vuelve a directo.
- [x] #6 Al estar abierto, encadena el upstream al HTTP proxy de gluetun (`gluetun.system.svc.cluster.local:8888`).
- [x] #7 Observabilidad: estado del circuito (abierto/cerrado, motivo, nº de conmutaciones) consultable en Loki/Grafana.
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [ ] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **2026-12-14 — latencia de gluetun (~7,5 s/petición).** El 13/12 Seerr marcó como FAILED 5 peticiones (timeout de 10 s) aunque `laliga-proxy` ya había conmutado a gluetun. Causa: con el `ndots:5` por defecto, el resolver de gluetun prueba antes los 3 dominios de búsqueda `*.cluster.local`, que su DNS (127.0.0.1) nunca responde → 3 × 2 s de timeout por cada conexión nueva. Medido: `api.radarr.video` 7,70 s frente a `api.radarr.video.` (FQDN) 1,55 s. Arreglo: `dnsConfig` con `ndots:1` en el pod de gluetun.

- **2026-12-29, revisión para cerrar.** Radarr, Sonarr, Lidarr y Prowlarr tienen `laliga-proxy` como proxy en su configuración. En 21 días de logs el circuito se abrió 68 veces. El disparador B se implementó por fallo de DNS o de conexión TCP, no por códigos HTTP: el proxy retransmite el TLS sin abrirlo y no ve los códigos. Por eso el criterio #4 queda sin marcar.
<!-- SECTION:NOTES:END -->

## Final Summary

<!-- SECTION:FINAL_SUMMARY:BEGIN -->
laliga-proxy da salida directa a los *arr y desvía por gluetun los destinos bloqueados, según hayahora.futbol y un circuit breaker por IP. Se cierra con el criterio #4 sin marcar a petición del usuario: el circuito salta por fallos de conexión, no por códigos HTTP.
<!-- SECTION:FINAL_SUMMARY:END -->
