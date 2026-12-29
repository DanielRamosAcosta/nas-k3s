---
id: NASKS-3
title: Set up declarative DNS management from Kubernetes with external-dns
status: Done
assignee: []
created_date: 2026-03-09 16:50
labels:
  - infra
  - feature
  - kubernetes
dependencies: []
references:
  - https://github.com/kubernetes-sigs/external-dns
  - https://kubernetes-sigs.github.io/external-dns/latest/docs/sources/traefik-proxy/
  - src/main/kotlin/namespaces/system/cloudflare/Cloudflare.kt
  - src/main/kotlin/dsl/traefik/IngressRoute.kt
  - src/main/kotlin/platform/Traefik.kt
priority: medium
ordinal: 55000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Que declarar `IngressRoute(api, at = PublicHost("pepe"))` cree `pepe.danielramos.me` en Cloudflare, y que quitarlo lo borre. Se hace con external-dns.

## 🎯 Contexto funcional

Hoy cada subdominio se da de alta a mano en Cloudflare y nadie lo borra cuando deja de usarse. Hay 15 publicados con `IngressRoute`: argocd, auth, books, cloud, couchdb, facturas, grafana, gym, invidious, matrix, mcmap, media, music, photos y seerr.

## ⚙️ Contexto técnico

- **external-dns v0.24.0**, app propia en `system`, con la fuente `traefik-proxy`. Traefik no publica su IP en el estado del `IngressRoute`, así que cada uno necesita la anotación `external-dns.kubernetes.io/target`. La pone el helper de `platform/Traefik.kt`.
- **Destino:** CNAME a `nas.danielramos.me`, cuya IP sigue manteniendo `cloudflare-ddns`.
- **Proxy de Cloudflare:** activado por defecto (`--cloudflare-proxied`). `photos` va sin proxy y debe seguir así: hoy ya es un CNAME a `nas` y resuelve a la IP pública directa (comprobado el 2026-12-22), así que conserva el mismo destino.
- **Propiedad:** external-dns solo modifica o borra registros con un TXT suyo (`cname-<sub>` para un CNAME, `a-<sub>` para un A). Los 15 actuales no lo tienen: los ignora hasta que se adopten.
- **Permisos:** `list`/`watch` de `ingressroutes`, `ingressroutetcps` e `ingressrouteudps` (`traefik.io`).
- **Token:** `Zone Read` + `DNS Edit`. El cifrado strict incluye el nombre del Secret, así que el texto cifrado de `cloudflare-ddns` no se puede copiar: hay que volver a sellar el valor.
- **Fuera de alcance:** el dnsmasq local y los registros sin `IngressRoute` que sí se usan: `nas`, `ssh`, `mc` (Minecraft) y `vpn` (acceso SSH). No se adoptan ni se borran.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Un `IngressRoute` nuevo con `PublicHost` crea su registro sin tocar Cloudflare a mano
- [x] #2 Al quitarlo, se borran el registro y su TXT
- [x] #3 Los 15 subdominios actuales quedan adoptados, sin corte y con el mismo proxy que tenían
- [x] #4 `nas`, `ssh`, `mc` y `vpn` siguen intactos
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Una fase cada vez: implementar, desplegar, verificar y solo entonces pasar a la siguiente.

### Fase 0 — Token e inventario (sin despliegue, solo lectura)

1. Leer la zona con el token de `cloudflare-ddns`, sin imprimirlo, y guardar el inventario fuera del repo. Todo en una sola ejecución, para que el `trap` borre siempre el fichero del token. Guardar como script y lanzarlo con `bash`:
   ```bash
   set -euo pipefail; umask 077
   H=$(mktemp); trap 'rm -f "$H"' EXIT
   { printf 'Authorization: Bearer '; kubectl -n system get secret cloudflare-ddns-sealed-secret -o jsonpath='{.data.CLOUDFLARE_API_TOKEN}' | base64 -d; } > "$H"
   API=https://api.cloudflare.com/client/v4
   ZONE=$(curl -s -m 15 -H @"$H" "$API/zones?name=danielramos.me" | jq -r '.result[0].id // empty')
   [ -n "$ZONE" ] || { echo "El token no ve la zona"; exit 1; }
   curl -s -m 15 -H @"$H" "$API/zones/$ZONE/dns_records?per_page=500" > ~/dns-danielramos-backup.json
   jq -r '.result[] | [.type,.name,.content,.proxied] | @tsv' ~/dns-danielramos-backup.json
   ```
2. Confirmar en la salida que `photos` es un CNAME a `nas` sin proxy.
3. **Checkpoint:** se listan los 15 y se sabe el tipo (A, AAAA o CNAME), el destino y el proxy de cada uno. Si la API da error o no ve la zona, crear un token nuevo en Cloudflare con `Zone Read` + `DNS Edit`, solo para esta zona.

### Fase 1 — external-dns con un dominio de prueba

1. `Versions.kt`: `EXTERNAL_DNS = "registry.k8s.io/external-dns/external-dns:v0.24.0"`.
2. Sellar el token para el nuevo Secret, sin imprimirlo:
   ```bash
   kubectl -n system get secret cloudflare-ddns-sealed-secret -o jsonpath='{.data.CLOUDFLARE_API_TOKEN}' | base64 -d | ./scripts/encrypt-secret.sh system external-dns-sealed-secret
   ```
   Guardar la salida en `namespaces/system/externaldns/Secrets.kt`, como `CF_API_TOKEN` de `ExternalDnsSecret`.
3. `dsl/Manifest.kt`: parámetro opcional `annotations` en `CustomResource`, que pasa a `objectMeta`.
4. `namespaces/system/externaldns/ExternalDns.kt` (`NasApp("external-dns", Namespace.SYSTEM)`), añadida a `Main.kt` junto a `Cloudflare`:
   - `ClusterAccess { ListWatch("traefik.io", "ingressroutes", "ingressroutetcps", "ingressrouteudps") }`
   - Args: `--source=traefik-proxy`, `--provider=cloudflare`, `--domain-filter=$DOMAIN`, `--policy=sync`, `--txt-owner-id=nas`, `--cloudflare-proxied`, `--events`
   - Puerto 7979 y probes a `/healthz`
   - `RunAs(65532, 65532)`, `NonRoot()`, `Unprivileged()`, `ReadOnlyRootFilesystem()` y estrategia `RECREATE` (la imagen corre como root por defecto; el chart oficial usa estos valores)
5. En esa misma app, un `CustomResource` temporal: `IngressRoute` `dns-canary`, entrypoint `websecure`, regla ``Host(`dns-canary.danielramos.me`)``, servicio `noop@internal` (`kind: TraefikService`) y la anotación `target` a `nas.danielramos.me`.
6. `./gradlew spotlessApply`, `./gradlew detekt test` y `scripts/golden-master.sh`: deben salir solo `external-dns` (nueva, aún no existe en `manifests`) y `argocd` (gana su `Application`). El script termina con código 1, es lo esperado.
7. **Desplegar** con `/deploy`.
8. **Checkpoint:** los logs en Loki muestran la creación de `dns-canary` y su TXT, y ningún otro cambio (si no aparece `Changing record.`, sospechar de los permisos del token); `https://dns.google/resolve?name=dns-canary.danielramos.me&type=A` devuelve IPs de Cloudflare.

### Fase 2 — Comprobar el borrado

1. Quitar el `CustomResource` `dns-canary`.
2. **Desplegar** con `/deploy`.
3. **Checkpoint:** los logs muestran el borrado del CNAME y del TXT, y no se borra nada más.

### Fase 3 — Anotar todos los IngressRoute

1. `platform/Site.kt`: `PublicHost(subdomain, val proxied: Boolean = true)` y una constante compartida para el host `nas`, que también usa `Cloudflare.kt`.
2. `dsl/traefik/IngressRoute.kt`: parámetro opcional `annotations`.
3. `platform/Traefik.kt`: el helper añade `external-dns.kubernetes.io/target`, y `external-dns.kubernetes.io/cloudflare-proxied: "false"` si `!at.proxied`.
4. `Immich.kt`: `PublicHost("photos", proxied = false)`. Contrastar el proxy de los demás con el inventario de la fase 0.
5. `spotlessApply`, `detekt test` y golden master: solo cambian anotaciones, en los 15 `IngressRoute`.
6. **Desplegar** con `/deploy`.
7. **Checkpoint:** external-dns no crea, cambia ni borra nada, porque los 15 registros aún no son suyos. Las webs siguen respondiendo.

### Fase 4 — Adoptar los registros existentes (escribe en Cloudflare, sin despliegue)

1. Reutilizar el script de la fase 0 hasta la comprobación de `ZONE` y añadirle lo siguiente. Cada tanda es una ejecución completa, que crea y borra su propio fichero de token. Empezar solo por `mcmap`, con el tipo del inventario en minúsculas como prefijo:
   ```bash
   adopt() { # tipo subdominio
     jq -n --arg n "$1-$2.danielramos.me" '{type:"TXT",ttl:1,name:$n,content:"\"heritage=external-dns,external-dns/owner=nas\""}' |
       curl -s -m 15 -H @"$H" -H 'Content-Type: application/json' -d @- "$API/zones/$ZONE/dns_records" | jq '.success,.errors'
   }
   adopt cname mcmap
   ```
2. **Checkpoint:** a los 2 minutos, `mcmap` responde igual y los logs no muestran errores. Un registro A pasará a CNAME (borrado y alta en un mismo lote): comprobarlo con uno de ese tipo antes de seguir.
3. Adoptar los otros 14, con `photos` y `auth` al final. No adoptar `nas`, `ssh`, `mc` ni `vpn`. Si un nombre tiene A y AAAA, adoptar los dos seguidos en la misma tanda: con uno solo, external-dns lo borraría sin crear el CNAME.
4. **Checkpoint:** repetir el inventario guardándolo en `~/dns-danielramos-after.json` (sin sobrescribir la copia) y compararlos: mismos nombres y proxy, más los TXT; `nas`, `ssh`, `mc` y `vpn` idénticos. Los comentarios que tuvieran los registros adoptados se pierden; quedan en la copia.

**Marcha atrás:** `replicas = 0` en `external-dns` por git detiene los cambios; los registros se restauran desde la copia.

### Fase 5 — Cierre

1. Revisar los registros que queden sin `IngressRoute`, salvo `nas`, `ssh`, `mc` y `vpn`, y decidir con el usuario si se borran.
2. Rellenar las notas y pedir el OK para pasar a `Done`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **Fase 0 (2026-12-22):** el token de `cloudflare-ddns` lee la zona. Los 15 subdominios son CNAME a `nas`, con proxy salvo `photos`: no hay ninguna conversión de A a CNAME y todos se adoptan con `adopt cname <sub>`.
- **Candidatos a borrar en la fase 5:** `git` y `webdav` apuntan a `nas` pero no tienen `IngressRoute`. Los demás registros sin `IngressRoute` (raíz, `www`, `agenthorse` y los de correo) no apuntan al NAS y no se tocan.
- **Fases 1 y 2 (#559, #560):** `dns-canary` se creó al desplegar y se borró al quitar su `IngressRoute`, con su TXT. El resto de la zona no cambió.
- **Fase 3 (#561):** el helper `IngressRoute` anota los 15 subdominios. Sin cambios en Cloudflare.
- **Fase 4 (2026-12-22):** adoptados los 15 con un TXT `cname-<sub>` cada uno. Son la única diferencia con la copia de la zona, y las webs responden igual.
- **Token:** se mantiene el de `cloudflare-ddns` («NAS DDNS», token de cuenta), limitado a esta zona con `Zone Read`, `DNS Write` y `Zone Settings Read`.
- **Fase 5 (2026-12-22):** borrados `git` y `webdav`, que apuntaban a `nas` sin `IngressRoute` y daban 404.
<!-- SECTION:NOTES:END -->
