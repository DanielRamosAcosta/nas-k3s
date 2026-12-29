---
id: NASKS-124
title: Refactor del DSL de Kotlin - más capacidades para simplificar las apps
status: Done
assignee: []
created_date: 2026-12-08 10:00
labels:
  - kotlin-migration-review
  - cdk8s
  - refactor
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Ampliar el DSL de cdk8s (núcleo, integraciones y `platform`) con capacidades que hagan el código de las apps (`namespaces/**` y `Main.kt`) más corto, más declarativo y con las dependencias entre servicios visibles. Ninguno de los puntos cambia el YAML generado: el golden master debe seguir ✅ en todas las apps.

## 🎯 Contexto funcional

Tras separar el DSL en núcleo, integraciones y plataforma, un análisis de las 25 apps portadas (y de los manifiestos de las que faltan) encontró patrones que se siguen repitiendo a mano o que esconden dependencias. Los cinco puntos de abajo salen de ese análisis, junto con tres limpiezas de convenciones actuales que esconden demasiado.

## ⚙️ Contexto técnico

**1. Rellenar valores conocidos en los ficheros de configuración al generar el YAML.** `invidious/config.json`, `immich.json` y `sftpgo.json` repiten a mano el host y el puerto de Postgres, sus dominios públicos y URLs internas (unos 11 literales). Por eso Invidious y Sftpgo dependen de Postgres sin que se vea en `Main.kt`. Propuesta: marcadores en los ficheros de `resources/` que Kotlin rellena al sintetizar con valores no secretos que ya conoce (`ServiceRef`, `PublicHost`):

```kotlin
File("sftpgo.json", "/etc/sftpgo", "DB_HOST" to database.host, "PUBLIC_URL" to host.url)
```

La sintaxis del marcador no puede ser `$VAR` (la usa `envsubst` en `Template`), y conviene que el fichero fuente siga siendo JSON válido (ojo con los números, p. ej. el puerto). Escala a unos 17 ConfigMaps de fichero de las apps aún no portadas (authelia, grafana, matrix, facturascripts, loki, victoriametrics, crowdsec…). Capa: núcleo (`File`/`ConfigMap(fileName)` con sustitución opcional); `Template` aceptaría lo mismo para lo no secreto.

**2. Credenciales de base de datos con tipo: `database.login(user)`.** `Postgres(...)` y `MariaDb(...)` devuelven un servidor con tipo; una "sesión" de usuario da host, puerto, nombre de la base, usuario y contraseña. Hoy las 5 apps con BD repiten `database.host`/`port` y `user.role`, y nada impide pasarle Postgres a Grimmory con un usuario de MariaDB.

```kotlin
val db = database.login(PostgresUser.SEERR)
ConfigMap("DB_HOST" to db.host, "DB_PORT" to db.port, "DB_USER" to db.user, "DB_NAME" to db.name)
DatabasePassword("DB_PASS", db)
// Grimmory: "DATABASE_URL" to db.jdbcUrl
```

Capa: `namespaces/databases` (o `platform` si se generaliza). Encaja hacerlo junto con el punto 1.

**3. El SealedSecret de `Env { }` toma el nombre del workload**: `<workload>-sealed-secret`, igual que el ConfigMap de entorno ya es `<workload>-config-env`. Encajan los 13 usos dentro de `Env`/`Template`; desaparecen los 4 `purpose = …` (exporters de deluge, immich y postgres, y el companion de invidious). `DatabasePassword` (`-shared-`) y los SealedSecret a nivel de app siguen explícitos. Excepción futura: en matrix los secretos se llaman `matrix-synapse-…` aunque el workload es `synapse`. Capa: integración `sealedsecrets`.

**4. `IngressRoute(...)` devuelve el `ServiceRef`**, así exponer una app y devolver su Service queda en una sola expresión (Jellyfin pasa de 3 líneas a 1). Las 7 apps con IngressRoute siguen `IngressRoute(ServiceFor(x), PublicHost(...))`. No ir más allá (una plantilla "WebApp" que esconda el Deployment), porque en esas 7 apps el contenido del pod es lo que varía. Capa: `platform/Traefik.kt` (y opcionalmente la integración `traefik`).

**5. Referencias a servicios aún no portados**: un `ServiceRef` declarado para servicios que todavía viven fuera del DSL, en vez de URLs literales. Hoy hay 2 en Kotlin: Norznab (`http://tor-proxy.arr.svc.cluster.local:8118`) y `CrowdsecBouncer` (`crowdsec-service.system…:8080`). Así la dependencia aparece en `Main.kt`. Es temporal: desaparece al portar tor-proxy y crowdsec. Capa: `platform`.

**Limpiezas de convenciones actuales** (tampoco cambian el YAML):
- **`Exporter(of = "node", …)`**: el nombre real (`node-exporter`) no aparece escrito en ningún sitio y un `grep` no lo encuentra; 2 de 6 exporters sueltos sobrescriben `name`, así que `of` es ceremonia. Pasar a `Exporter("node-exporter", …)` con el nombre completo. Vigilar que el `Exporter` suelto no crezca más (ya tiene 9 parámetros).
- **Dos formas de declarar el scraping**: `Port(n, scrape = true)` solo lo usa Navidrome. Dejar `MetricsPort` más un `Scrape(n)` explícito.
- **`ConfigMap` significa tres cosas** (`dsl.config.ConfigMap(fileName)`, el miembro `EnvScope.ConfigMap(name, …)` y la extensión de `platform`). Dar al ConfigMap de variables de entorno un nombre propio.

**A vigilar**: `Exporter` suelto y `Servarr` van acumulando parámetros (`pod = {…}`, `scrape`, `daemonSet`, `library`…). Si siguen creciendo acabarán siendo un segundo `Deployment` con otra forma; en ese caso, mejor partirlos o volver a escribir el `Deployment` explícito en las apps que se salgan del caso común.

**Para el CI de la nueva cadena** (cuando se cree su tarea): el golden master se queda como herramienta permanente (`scripts/golden-master.sh`, diff de `dist/` contra la rama `manifests`), y deja de necesitar el normalizador de `migration/` en cuanto `manifests` la publique Kotlin. Que cada PR publique el diff entre `dist/` (lo que genera Kotlin) y la rama `manifests` (lo desplegado).

**Fuera de alcance (cambia el YAML, iría por `main`)**: `envsubst` sin lista de variables sustituye cualquier `$algo`, así que la clave `"$schema"` de `immich.json` sale vacía en el fichero generado. Ya pasa en producción y no parece dañino; se corregiría limitando `envsubst` a las variables declaradas.

**Descartado en el análisis**: derivar la subruta de `AppData`/`ColdData` del punto de montaje (acierta en 10 de 15), `TZ` como política global (cambiaría pods que hoy no la tienen), crear el Service automáticamente (escondería un recurso) y un helper "linuxserver" (solo 3 usos tras `Servarr`).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Los ficheros de configuración reciben de Kotlin los valores no secretos que el DSL ya conoce (hosts, puertos, dominios); Invidious y Sftpgo reciben `database` en `Main.kt`
- [x] #2 Las apps con base de datos obtienen host, puerto, base, usuario y contraseña de un `login(user)` con tipo, sin poder mezclar servidor y usuario de motores distintos
- [x] #3 El SealedSecret declarado dentro de `Env { }`/`Template` se llama `<workload>-sealed-secret` sin `purpose` explícito
- [x] #4 `IngressRoute(...)` devuelve el `ServiceRef` y las apps que exponen y devuelven su Service lo hacen en una expresión
- [x] #5 Las URLs de servicios aún no portados (tor-proxy, CrowdSec) salen de un `ServiceRef` declarado y visible en `Main.kt`
- [x] #6 Limpiezas: `Exporter` suelto con nombre completo, una sola forma de declarar el scraping y un nombre propio para el ConfigMap de variables
- [x] #7 El golden master sigue ✅ en todas las apps portadas
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- #1: en lugar de marcadores en `resources/`, las configs de Sftpgo, Invidious e Immich son data classes de Kotlin serializadas (`toJson`/`toYaml` con `Naming`), separadas en `XConfigModel.kt` (tipos) y `XConfig.kt` (valores). Los hosts, puertos y URLs salen de `DatabaseLogin`, `PublicHost`, `OidcProvider` y `ServiceRef.clusterUrl()`.
- #2: `DatabaseServer<U>` y `database.login(user)` → `DatabaseLogin`.
- #4: `IngressRoute.publishing(Service.exposing(x), at = host)` devuelve el `ServiceRef`.
- #3: `EnvScope.SealedSecret(data)` declara `<workload>-sealed-secret`; el `purpose` solo existe en la variante de app (`SealedSecret(data, purpose = …)`), que usan `DatabasePassword` (`<app>-shared-sealed-secret`) y los secretos montados como fichero.
- #6: `Exporter(name, image, …)` suelto recibe el nombre completo (`"node-exporter"`, `"kube-state-metrics"`…); el scraping se declara siempre con `Scrape(port)` o `MetricsPort(port)`, y `scrape = false` cuando VictoriaMetrics lo recoge desde un job propio; el ConfigMap de variables es `Variables(...)` → `<workload>-config-env`.
- #7: las 29 apps portadas salen ✅. El golden compara como texto las plantillas `{{ … }}` sin comillas (la clave JWKS de Authelia), para poder parsear el resto del fichero.
- #5: tor-proxy se eliminó en `main` y CrowdSec está portado: `Crowdsec(...)` devuelve el `CrowdsecLapi` que reciben las apps en `Main.kt`, y su bouncer toma el host del `ServiceRef`.
<!-- SECTION:NOTES:END -->
