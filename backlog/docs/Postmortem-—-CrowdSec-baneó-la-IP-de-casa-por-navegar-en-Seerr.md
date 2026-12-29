---
id: doc-10
title: Postmortem — CrowdSec baneó la IP de casa por navegar en Seerr
created_date: '2026-12-13'
labels:
  - postmortem
  - crowdsec
  - security
---

# Postmortem — CrowdSec baneó la IP de casa por navegar en Seerr

## Resumen

CrowdSec baneó durante ~27 min la IP pública de casa con el escenario `crowdsecurity/http-crawl-non_statics`. Como el bouncer de Traefik aplica el ban a todo el ingress, dejaron de cargar **todos** los servicios públicos desde casa (el primer síntoma se vio en Photos/Immich). La causa fue tráfico legítimo: el frontend de Seerr lanza ráfagas de llamadas a su API.

- **Impacto**: ningún servicio expuesto respondía desde la red de casa. El resto de internet no se vio afectado.
- **Duración**: 12:49 → ~13:16 UTC (el ban era de 4 h; se levantó a mano).
- **Severidad**: baja. Fue un autobloqueo, no hubo pérdida de datos ni exposición.

## Cronología (UTC)

| Hora | Evento |
|---|---|
| 12:48:45 | Al navegar por Seerr, el navegador pide en paralelo ~41 recursos `GET /api/v1/movie/<id>` y `/api/v1/request/<id>`, todos con 200 |
| 12:49:00 | El agente CrowdSec (que lee los access logs de Traefik desde Loki) dispara la alerta 8766 `http-crawl-non_statics` → ban de 4 h |
| ~13:10 | Se detecta que Photos no carga y se sospecha de CrowdSec |
| ~13:15 | `cscli decisions list --ip <ip-de-casa>` confirma el ban. `cscli alerts inspect 8766 -d` muestra `target_fqdn: seerr.danielramos.me` |
| ~13:16 | `cscli decisions delete --ip <ip-de-casa>` → acceso restaurado |

## Causa raíz

`http-crawl-non_statics` (de `crowdsecurity/base-http-scenarios`, que se instala como dependencia de la colección `crowdsecurity/traefik`) cuenta las peticiones a recursos no estáticos por IP y salta cuando el bucket se llena en poco tiempo. Las SPA como Seerr hacen justo eso en un uso normal: cada tarjeta visible pide su ficha a la API. El escenario no sabe distinguir un usuario autenticado de un crawler.

Factores que lo agravan:
- El ban es **por IP y global en el ingress**: un falso positivo en un servicio corta todos los demás.
- La IP de casa es dinámica (Telefónica), así que una whitelist por IP no es una solución estable.

## Resolución

- **Inmediata**: borrar la decisión con `cscli decisions delete`.
- **Permanente**: whitelist de parser `lib/system/crowdsec/seerr-api-whitelist.yaml` (etapa `s02-enrich`) que descarta los eventos de `seerr.danielramos.me` con path `/api/v1/*` **y status 200**. Seerr devuelve `401` en esas rutas sin sesión, así que solo se ignora el tráfico autenticado. Un atacante sin login sigue contando para los escenarios.

## Lecciones

- Si "no carga nada desde casa" pero sí desde el móvil con datos, sospecha primero de CrowdSec:
  ```bash
  kubectl -n system exec deploy/crowdsec-lapi -- cscli decisions list --ip "$(curl -s https://api.ipify.org)"
  kubectl -n system exec deploy/crowdsec-lapi -- cscli alerts inspect <alert-id> -d   # qué host/paths lo dispararon
  kubectl -n system exec deploy/crowdsec-lapi -- cscli decisions delete --ip <ip>
  ```
- Las whitelists conviene acotarlas por host + path + status para no abrir un hueco general. Los campos disponibles (`evt.Meta.*`) son los que salen en el bloque *Events* de `cscli alerts inspect -d`.
- Si otra SPA (Jellyfin, Immich…) vuelve a provocarlo, añade una whitelist del mismo tipo para ese host. No relajes el escenario globalmente.

## Referencias

- NASKS-152 (Evitar que CrowdSec banee la navegación legítima por Seerr)
