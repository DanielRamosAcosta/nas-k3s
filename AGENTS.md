# CLAUDE.md

Este archivo proporciona orientación a Claude Code (claude.ai/code) al trabajar con el código de este repositorio.

## Visión general del proyecto

Infraestructura-como-código de un homelab K3s en un NAS personal. Cada app se declara en **Kotlin** con un DSL tipado sobre los modelos de fabric8; `./gradlew synth` genera los manifiestos y Argo CD los despliega por GitOps. Gestiona un stack self-hosted: aplicaciones de medios, bases de datos, monitorización, autenticación y servicios de sistema.

## Herramientas disponibles

- **jq** / **yq** — Para inspeccionar JSON/YAML (p. ej. los manifiestos de `dist/`)
- **skopeo** — Disponible para buscar la versión adecuada de una imagen Docker.

## Seguridad

**NUNCA pases secretos a través del contexto de Claude. NUNCA.** Esto incluye claves privadas, contraseñas, claves de API, tokens, secretos de cliente OIDC, o cualquier otro valor sensible — no los imprimas, no hagas echo, no los pegues en un prompt, ni los incluyas en argumentos de herramientas donde quedarían capturados en la conversación.

Cuando necesites generar claves/secretos:

1. **Redirige siempre la salida a un archivo** en lugar de imprimirla en stdout (donde acabaría en el contexto).
   ```bash
   # MAL — el secreto acaba en el contexto de Claude:
   openssl rand -base64 32

   # BIEN — el secreto va a un archivo, nunca se muestra:
   openssl rand -base64 32 > /tmp/secret.txt
   ```
2. **Canaliza el archivo hacia el comando que lo consume** (p. ej. el script de cifrado) sin leer nunca su contenido:
   ```bash
   cat /tmp/secret.txt | ./scripts/encrypt-secret.sh <namespace> <sealed-secret-name>
   ```
3. **Elimina el archivo inmediatamente después de usarlo — esto es crítico.**
   ```bash
   rm -f /tmp/secret.txt
   ```

Solo la salida cifrada (SealedSecret) es segura para commitear y para mostrar. El secreto en texto plano nunca debe leerse con la herramienta Read, imprimirse ni exponerse de ninguna otra forma en la conversación.

## Añadir un nuevo servicio: minimizar la configuración

**Comprueba siempre los valores por defecto antes de escribir configuración.** La tendencia es copiar una configuración generada completa e incluirlo todo — esto genera ruido y dificulta detectar los valores reales que no son por defecto.

Antes de escribir `homeserver.yaml`, `config.yaml`, o cualquier archivo de configuración de un servicio:

1. Lee la documentación oficial o la configuración por defecto que genera la imagen (`--generate-config`, `-e`, dry-run, etc.) para saber cuáles son realmente los valores por defecto.
2. Incluye solo valores que difieran del valor por defecto, que sea obligatorio establecer explícitamente (p. ej. `report_stats` en Synapse), o que tengan una razón concreta para especificarse.
3. Para rutas (directorio de datos, signing key, media store, etc.) — comprueba si es viable montar en la ruta por defecto antes de añadir una sobreescritura en la configuración.
4. Para la configuración de listener/red — comprueba qué campos tienen valores por defecto sensatos (`tls: false`, `type: http`) frente a cuáles realmente hay que establecer (`bind_addresses`, `x_forwarded`).

Un archivo de configuración con 10 líneas donde cada línea importa es mejor que 40 líneas donde 30 son valores por defecto.

## Permisos mínimos

### Principios

1. **Permisos mínimos en todos los contenedores:** sin root, `drop: ALL`, sin escalada, seccomp y raíz de solo lectura. También init containers, CronJobs, exporters y charts. Toda excepción se declara en el código y su motivo se explica en el commit.
2. **Un uid propio por app,** sin colisiones entre ellas ni con el host.
3. **El usuario del NAS gestiona medios y descargas sin `sudo`,** con un grupo `media` solo para las apps que lo necesitan. Sin ACL.
4. **Cada app ve solo sus datos,** en solo lectura si no escribe. Nada escribible por todos en el host.
5. **Seguro por defecto:** lo pone el DSL; relajarlo es lo que hay que escribir.
6. **Se verifica solo:** el CI falla si algo incumple.
7. **Reproducible:** dueños y permisos del host declarados en NixOS.
8. **Sin riesgo para los datos:** una app cada vez, con copia previa y vuelta atrás.

### Al añadir una app

1. **Dale un uid en `AppUser`** (`platform/AppUser.kt`): el siguiente libre, sin reutilizar nunca el de una app retirada. Con esa entrada, el DSL aplica todas las restricciones. No uses el uid que trae la imagen: aunque su documentación indique uno, casi siempre funciona con otro.
2. **Prueba la imagen en local con las mismas restricciones** (`docker run --user <uid>:<uid> --cap-drop ALL --security-opt no-new-privileges --read-only`). Si ya tiene datos, prueba con una copia de ellos: una carpeta vacía no enseña los mismos fallos.
3. **Relaja solo lo que falle, y lo menos posible:** antes que nada, un `emptyDir` o `Tmp()` donde escriba; después `Unprivileged("CAP")`, `WritableRootFilesystem()` y, como último recurso, `RunAsRoot()`. Cada pod tiene su propio user namespace (`hostUsers: false`): `HostUsers()` lo quita, y solo hace falta si monta `/dev`, `/proc` o `/sys` del host o necesita una capacidad real sobre él.
4. **Declara el dueño de sus carpetas** de `/data` y `/cold-data` en el repo `system` (`hosts/nas/app-directories.nix`) y actívalo. Esas reglas no son recursivas: si la carpeta ya tiene datos, haz además un `chown -R` a mano, con la app parada y una copia previa. No uses un init container root para eso.
5. **Si comparte medios o descargas,** añade `ShareMedia()` y haz que cree los ficheros con umask `002` (`GroupWritableCommand` si la imagen no lo permite de otra forma).
6. **Tras desplegar, usa una función real de la app** y busca en Loki `permission denied`, `EACCES`, `EROFS` y `not permitted`, también unas horas después: hay apps que solo escriben al usarlas.

### Fallos típicos

- **El contenedor sale con código 1 y sin logs:** muchas imágenes hacen `chown -R` al arrancar como root y, si dentro hay un montaje de solo lectura, abortan antes de escribir nada. Le pasaba a `apache/couchdb` con su `local.ini`; al correr con un uid sin privilegios se salta ese paso.
- **`fsGroup` no afecta a los `hostPath`:** el kubelet no les cambia el dueño.
- **Un uid desconocido para la imagen recibe `HOME=/`:** si la app depende de su carpeta personal, fija `HOME`.

## Comentarios y commits

1. **Por defecto, sin comentarios.** Antes de escribir uno, prueba con un nombre mejor, un tipo o un test.
2. **Comenta solo lo que parece un error y no lo es, o lo que se rompería si alguien lo «limpia».** Una o dos líneas, junto al código afectado.
3. **El porqué va en el commit:** el motivo del cambio, las alternativas descartadas y cómo se ha probado. El squash de la PR tiene que conservarlo. Para entender una decisión, mira `git log` y `git blame`.

## Observabilidad: logs

**Consulta siempre los logs vía Loki a través del servidor MCP `grafanaSelfHosted`. NO uses `kubectl logs` para inspeccionar logs.**

Loki agrega los logs de cada pod del clúster y permite filtrar por rango de tiempo, nivel y patrón sin necesidad de que el pod siga existiendo. `kubectl logs` solo ve la instancia de contenedor actual y pierde el historial en los reinicios.

Flujo típico:
1. `mcp__grafanaSelfHosted__list_datasources` con `type: loki` → obtén el `uid` del datasource (actualmente `P8E80F9AEF21F6940`).
2. `mcp__grafanaSelfHosted__query_loki_logs` con un selector LogQL. Etiquetas útiles: `namespace`, `pod`, `container`, `service_name`, `level`.
   - Ejemplo: `{namespace="media", pod=~"immich.*"} |~ "(?i)error|warn|fail"`
3. Si no estás seguro de las etiquetas, usa `list_loki_label_values` (p. ej. `labelName: namespace`) antes de consultar.
4. Para flujos ruidosos, prefiere `query_loki_patterns` o `find_error_pattern_logs` para agrupar errores.

Chuleta de namespaces: `argocd`, `arr`, `business`, `communications`, `databases`, `ingress` (solo configuración de Traefik, sin pods), `kube-system`, `media`, `monitoring`, `system`. (Las apps se agrupan por categoría, no por namespace propio de cada app — p. ej. immich vive en `media`, no en `immich`.)

`kubectl logs` solo es aceptable como último recurso cuando el propio Loki/Alloy está roto.

## Comandos clave

```bash
# Sealed Secrets
echo -n 'value' | ./scripts/encrypt-secret.sh <namespace> <sealed-secret-name>  # Ámbito estricto
echo -n 'value' | ./scripts/encrypt-secret.sh --cluster-wide                     # Ámbito cluster-wide

# Generar los manifiestos
./gradlew synth                                        # Genera dist/<app>/<Kind>-<name>.yaml
./gradlew spotlessApply                                # Formatea (ktfmt); el CI exige spotlessCheck
./gradlew detekt test                                  # Análisis estático y tests de arquitectura (Konsist), como el CI

# Tras cambiar una dependencia o un plugin de Gradle: anota sus huellas (gradle/verification-metadata.xml) y revisa el diff
./gradlew --write-verification-metadata sha256 dependencies synth spotlessCheck detekt test

# Golden master: diff, app a app, de lo generado contra lo desplegado (rama manifests)
scripts/golden-master.sh                               # Todas las apps
scripts/golden-master.sh <app> ...                     # Solo las indicadas

# Despliegue (GitOps vía ArgoCD — NUNCA apliques manifiestos con kubectl apply)
# 1. Commit + push a main
# 2. CI exporta los manifiestos a la rama 'manifests'
# 3. ArgoCD detecta los cambios (consulta la rama cada 2-3 minutos) y SINCRONIZA AUTOMÁTICAMENTE
scripts/argocd-refresh.sh                              # Que ArgoCD mire ya si hay cambios, tras el paso 2 (o solo en <app> ...)
scripts/argocd-ui.sh                                   # Web de ArgoCD en http://localhost:8080, hasta pulsar Ctrl-C
```

### Conexión con el clúster (port-forward SSH)

Si falla la conexión con el clúster (p. ej. `kubectl` no llega al API server en `localhost:6443`), revisa primero si el puerto está redirigido. Si no lo está, abre el túnel SSH:

```bash
ssh -fN -L 6443:localhost:6443 nas
```

## Arquitectura

### Toolchain
- **Kotlin + Gradle** (JDK 25) — `./gradlew synth` ejecuta `Main.kt`, que genera todos los manifiestos en `dist/`
- **fabric8 kubernetes-model** — tipos de la API de Kubernetes; el DSL construye sobre ellos
- **Helm** — los charts (Traefik, Argo CD, Sealed Secrets, Reloader, CrowdSec) se renderizan con `helm template` durante el synth; hace falta `helm` en el PATH
- **ktfmt** vía Spotless — formato obligatorio

### Estructura de directorios
- **`src/main/kotlin/Main.kt`** — La lista de apps del NAS (`Nas(SealedSecrets, Reloader, …)`).
- **`src/main/kotlin/dsl/`** — DSL genérico de Kubernetes: workloads, pods, config, Services, Helm, Traefik, SealedSecrets, Argo CD, políticas.
- **`src/main/kotlin/platform/`** — Convenciones del NAS: `NasApp`, `Namespace`, almacenamiento (`AppData`, `ColdData`, `MediaLibrary`), hosts (`PublicHost`), probes, políticas comunes (`NasPolicies`), `RenderTemplates`.
- **`src/main/kotlin/namespaces/<namespace>/<app>/`** — Una app por paquete: `<App>.kt` (el `NasApp`) y `Secrets.kt` (sus valores sellados).
- **`src/main/kotlin/versions/Versions.kt`** — Todas las imágenes (`Images`) y charts (`Charts`), una por línea para Renovate.
- **`src/main/resources/`** — Ficheros que se publican tal cual (scripts, dashboards, configs que no se generan desde Kotlin).
- **`dist/`** — Manifiestos generados (en gitignore).

### Patrón de app

Cada app es un `object` que extiende `NasApp(name, Namespace.X)`. Lo que otras apps usan de ella (sus Services, su login de BD, sus clientes OIDC…) son valores fuera de `declare`; los recursos se emiten dentro:

```kotlin
object Navidrome : NasApp("navidrome", Namespace.MEDIA) {
  private val host = PublicHost("music")
  private val api = service(4533)

  override fun AppScope.declare(cluster: Cluster) {
    val navidrome = Deployment {
      Container(Images.NAVIDROME) {
        Port(4533)
        Env {
          Variables("ND_BASEURL" to host.url)
          SealedSecret(NavidromeSecret.entries)
        }
        Mounts { AppData("data") at "/data" }
        Memory(typical = 64.Mi, max = 512.Mi)
        StandardProbes(http("/ping"))
      }
    }
    Service(api, exposing = navidrome)
    IngressRoute(api, at = host)
  }
}
```

Para añadir una app: créala, fija su imagen en `Versions.kt` con su digest (`<imagen>:<tag>@sha256:…`, con `skopeo inspect --raw docker://<imagen>:<tag> | skopeo manifest-digest /dev/stdin`) y añádela a `Main.kt`. Los nombres (workloads, Services, SealedSecrets, ConfigMaps), la etiqueta `app` y las políticas comunes los deriva el DSL; no los escribas a mano salvo que algo externo exija un nombre concreto.

Todo contenedor declara `Memory(typical, max)`, o `synth` falla; en un chart, `Memory("<workload>", …)` dentro de `HelmChart`. `max` es más o menos el doble del pico de `container_memory_rss`, no de `working_set`, que incluye caché de disco. Java, Node y .NET calculan su heap a partir de `max`.

Las capacidades transversales son interfaces que la app implementa y que otra app recoge con `cluster.all<T>()`: p. ej. `UsesSso` (Authelia reúne los `oidcClients`) o `WatchedByCrowdsec`.

Las reglas de arquitectura (capas `dsl` → `versions` → `platform` → `namespaces`, toda app en `Main.kt` y en su propio paquete, `Secrets.kt` solo con enums de `SealedKey`) están en tests de Konsist (`src/test/kotlin`). Si uno falla, corrige el código; no relajes el test sin hablarlo.

El CI de cada PR también pasa kubeconform, Trivy (las excepciones aceptadas van en `.trivyignore.yaml`, cada una con su motivo), Pluto, gitleaks, zizmor y CodeQL, y comenta en la PR el diff de los manifiestos. Si la PR solo toca `backlog/` o el Markdown de la raíz, se salta lo que compila.

**Tras cualquier cambio, ejecuta `scripts/golden-master.sh`**: un refactor debe dejar todas las apps ✅; un cambio de comportamiento debe mostrar diff solo en las apps esperadas.

### Red y autenticación
- **Traefik** como ingress controller con CRDs IngressRoute y TLS de Let's Encrypt
- **Traefik solo ve el namespace `ingress`**, porque lee todos los Secrets de los namespaces que vigila. El DSL emite ahí las rutas, los middlewares, las opciones TLS y un Service `ExternalName` (`to-<service>`) hacia cada app. Un Secret que lea Traefik se declara con `IngressSecret(XSecret.entries, purpose = "…")` y se cifra para el namespace `ingress`; si sobra alguno, `synth` falla.
- **Authelia** proporciona OIDC/forward-auth; cada app declara sus clientes OIDC implementando `UsesSso`
- Los servicios se comunican internamente vía DNS de Kubernetes (`svc.cluster.local`)

### Conexiones entre apps (NetworkPolicies)

Un pod solo tiene la red que declara: sin nada declarado no tiene entrada, ni salida, ni DNS. Cada conexión se escribe una vez, en el pod que la inicia, y el DSL genera las políticas de los dos lados:

```kotlin
val seerr = Deployment {
  Reaches(Radarr.api, Jellyfin.api)
  Reaches(Internet.https)
  …
}
```

- `IngressRoute`, `MetricsPort`/`Scrape` y `ClusterAccess`/`NamespaceAccess` ya abren lo suyo: no hace falta `Reaches`.
- Si un manifiesto nombra el Service de otra app (`….svc.cluster.local`) sin su `Reaches`, `synth` falla. No detecta los nombres cortos ni las conexiones dentro de la misma app.
- No se puede filtrar por dominio: `Internet.https` es todo internet por el 443, sin los rangos privados.
- No afectan a los pods con `HostNetwork`.
- `ReachableFromAnywhere(puerto)` acepta conexiones de fuera del clúster. Solo lo usan Traefik y el router de Minecraft.
- Ninguna app puede quedarse sin políticas, y cada namespace bloquea por defecto: un pod creado a mano (`kubectl run`) no tiene red ni DNS.
- Los pods que pone k3s (CoreDNS, metrics-server…) declaran sus conexiones en `platform/K3sNetwork.kt`. Un namespace nuevo queda bloqueado al añadirlo a `Namespace`.
- Un pod nuevo tarda un par de segundos en entrar en las políticas: si conecta nada más arrancar, el primer intento puede fallar.

### Almacenamiento
- Todos los volúmenes usan **hostPath** directamente (sin PV/PVC) — más simple para un homelab NAS de un solo nodo
- Rutas de datos: `/data/*` (SSD, estado de apps) y `/cold-data/*` (HDD, medios/backups)
- Helpers: `AppData(sub)` → `/data/<app>/<sub>` (se crea solo), `ColdData(sub)` → `/cold-data/<app>/<sub>` `MediaLibrary(sub)` → `/cold-data/media/<sub>` y `SharedFolder(folder, sub)` → `/cold-data/<folder>/<sub>` (deben existir ya)

### Secretos (Sealed Secrets)

Todos los servicios usan **Bitnami Sealed Secrets**. El controlador corre en `kube-system` y descifra los recursos `SealedSecret` en recursos `Secret` normales dentro del clúster.

#### Ámbitos de cifrado

| Ámbito | Cuándo usarlo | Comando de cifrado |
|-------|-------------|-----------------|
| **strict** | Secretos específicos de un servicio (claves de API, secretos de cliente OIDC) | `echo -n 'value' \| ./scripts/encrypt-secret.sh <namespace> <sealed-secret-name>` |
| **cluster-wide** | Secretos compartidos (contraseñas de BD, SMTP) reutilizados entre namespaces | `echo -n 'value' \| ./scripts/encrypt-secret.sh --cluster-wide` |

**Importante**: No puedes mezclar valores cifrados en ámbito strict y cluster-wide en el mismo recurso SealedSecret. Usa recursos separados (p. ej. `<app>-sealed-secret` + `<app>-shared-sealed-secret`).

#### Dónde viven los valores cifrados

En el `Secrets.kt` de cada app, como enums de `SealedKey`. El nombre de cada entrada es la clave del Secret (y, al inyectarlo entero, la variable de entorno):

```kotlin
internal enum class NavidromeSecret(override val ciphertext: String) : SealedKey {
  ND_LASTFM_APIKEY("AgA98g35…"),
}
```

#### API del DSL

- `SealedSecret(XSecret.entries)` dentro de `Env { }` — emite `<workload>-sealed-secret` e inyecta todas sus claves como variables
- `SealedSecret(XSecret.entries, purpose = "…", clusterWide = true)` en el `declare` — emite `<app>[-<purpose>]-sealed-secret` y devuelve un `SecretRef`
- `"VARIABLE" from secretRef` (o `from secretRef[XSecret.KEY]`) — una variable desde una clave concreta
- Contraseñas de BD: `Postgres.login(PostgresUser.X)` / `MariaDb.login(MariaDbUser.X)` y `SealedSecret(db.password())`, que emite `<app>-shared-sealed-secret` con la clave `USER_PASSWORD` y **el mismo texto cifrado** que usa el Job que crea el usuario (ver la skill `add-new-ddbb-user`)
- Valkey: `ValkeyUrls("REDIS_URL" to ValkeyDatabase.X)` dentro de `Env { }` (o `Valkey[ValkeyDatabase.X]`, con `host`, `username` y `password()` por separado). Una app nueva necesita su entrada en `ValkeyDatabase` y en `ValkeyUser`, con una contraseña hexadecimal (`openssl rand -hex 32`) sellada en ámbito cluster-wide; añadirla reinicia Valkey y lo vacía
- `NamedSealedSecret(name, keys)` — solo cuando un consumidor externo exige un nombre exacto

#### Patrón: Config con secretos embebidos (plantilla + envsubst)

Para apps que necesitan un archivo de configuración que mezcla config pública + secretos (p. ej. immich, invidious, authelia, facturascripts, mautrix-whatsapp):

1. **ConfigMap** con la plantilla de la config (visible en git), con los secretos como `${VARIABLE}` (`templateVar(XSecret.KEY)` al generarla desde Kotlin)
2. **`RenderTemplates(plantilla) { … }`** en el pod — añade el init container `render-config` que ejecuta `envsubst` sobre un `emptyDir`, con las variables que le pases en el bloque (`Secret(ref)`, `"VAR" from ref`)
3. **Contenedor principal** monta el fichero renderizado: `rendered[plantilla] at "/ruta/fichero"`

Ejemplos: `Authelia.kt`, `FacturaScripts.kt`, `Matrix.kt`, `Immich.kt`.

Reloader reinicia el pod cuando cambia la plantilla o el SealedSecret, así que el fichero se vuelve a renderizar solo.

### ArgoCD

ArgoCD gestiona todos los despliegues vía GitOps. Es la app `ArgoCd` (`src/main/kotlin/namespaces/system/argocd/`), en el namespace `argocd`.

#### Arquitectura
- **CI** exporta los manifiestos a la rama `manifests` en cada push a main
- **ArgoCD** lee los YAMLs desde la rama `manifests` (sin plugins/sidecars)
- **Sin servidor** — `argocd-server` (API, web y webhook) no se despliega, porque podía modificar cualquier recurso del clúster. No hay nada publicado en internet ni login: `scripts/argocd-ui.sh` levanta la web en local con el acceso de `kubectl` de quien la lanza.
- **Detección de cambios** — ArgoCD consulta la rama cada 2-3 minutos. Para no esperar, `scripts/argocd-refresh.sh [app…]` una vez que el CI ha publicado en `manifests`.
- **Sincronización automática** — todas las Applications tienen `syncPolicy.automated` con `prune: true` y `selfHeal: true`. ArgoCD aplica los cambios de la rama `manifests` por sí solo y revierte cualquier drift en el clúster. No hace falta sincronizar a mano tras un push a main.

#### Los cambios de config reinician los pods automáticamente (Reloader) — NO hagas `kubectl rollout restart` a mano

**Stakater Reloader está instalado a nivel de clúster y se encarga de esto por ti. Nunca reinicies un pod manualmente solo para recoger un cambio de ConfigMap/Secret.**

La política `ReloadOnConfigChange` (en `NasPolicies`, `platform/Policies.kt`) estampa automáticamente cada Deployment/StatefulSet/DaemonSet con la anotación `reloader.stakater.com/auto: "true"`. Reloader vigila los ConfigMaps/Secrets que cada workload referencia y **reinicia el pod automáticamente (en unos segundos) cada vez que su contenido cambia** — incluyendo plantillas de config renderizadas con envsubst como `synapse-homeserver-tpl`.

Consecuencia para el flujo de despliegue: un cambio que solo afecta a un ConfigMap/Secret (sin cambio en el spec del Deployment) reinicia el pod por sí solo. Tras `/deploy`, ArgoCD sincroniza el nuevo ConfigMap automáticamente y Reloader reinicia el workload — todo sin intervención manual. Confirma vía los logs de Reloader (`{namespace="kube-system", pod=~"reloader.*"}` en Loki — busca "Changes detected in '<configmap>' ... updated '<workload>'") en lugar de reiniciar a mano.

#### Applications
Una Application por app (no por namespace), que sincroniza el directorio `<app>/` de la rama `manifests`. Las genera `Nas(...)` (`platform/NasApp.kt`) para cada app de `Main.kt`: al añadir una app a esa lista, ArgoCD la recoge automáticamente.

#### Jobs
Un Job no se puede modificar una vez creado, así que el DSL añade a su nombre una huella de su contenido (`postgres-create-user-immich-c2742b5b`): si cambia, ArgoCD crea el nuevo, que se ejecuta, y borra el anterior. Por eso todo `Job` debe poder repetirse sin efectos. No uses `Replace=true`/`Force=true`: rompen la comparación de ArgoCD (argoproj/argo-cd#29348).

#### CRÍTICO: Eliminar Applications de ArgoCD

**NUNCA borres una Application sin quitarle antes su finalizer.** Con él, al eliminarla se eliminan también TODOS los recursos del clúster que gestiona (prune). Esto tirará servicios.

```bash
# MAL — elimina del clúster todos los recursos gestionados por la app:
kubectl delete application -n argocd myapp

# BIEN — solo elimina el recurso Application, mantiene los recursos del clúster:
kubectl patch application -n argocd myapp --type merge -p '{"metadata":{"finalizers":null}}'
kubectl delete application -n argocd myapp
```

#### Server-Side Apply
La Application `argocd` usa `syncOptions: [ServerSideApply=true]` porque el CRD `applicationsets` supera el límite de 262KB de anotación para el apply del lado cliente.

## Preguntas y decisiones

Cuando pidas una decisión al usuario y tengas análisis suficiente para inclinar la balanza, **marca la opción que recomiendas con "(Recomendado)" y da el porqué en una frase** — no presentes las opciones de forma totalmente neutral obligando al usuario a reconstruir el trade-off. Reserva la neutralidad para cuando de verdad no haya una recomendación defendible.

## Gestión del proyecto

Todo el trabajo se gestiona con **Backlog.md** (2.x), en `backlog/`: tareas `NASKS-N` en `backlog/tasks/` y guías/runbooks en `backlog/docs/`. Tablero: `backlog board` (terminal) o `backlog browser` (web).

### Reglas

Si estas reglas y las guías de `backlog agent-instructions` se contradicen, mandan estas.

1. **NUNCA trabajar sin ticket**, tampoco en cambios triviales. Ten siempre una o más tareas en `In Progress` que representen el trabajo actual. Si no existe ninguna, encuentra o pregunta al usuario para crear la tarea apropiada antes de empezar.
2. **Tareas y documentos se modifican solo con el CLI `backlog`**, nunca editando el markdown a mano: así se conservan los metadatos y el historial. Para crear tareas, usa la skill `create-task`.
3. **Flujo de finalización.** Cuando una tarea esté terminada, marca los criterios verificados y confírmalo con el usuario. Solo tras su aprobación explícita: `backlog task edit NASKS-N -s Done` y commitea.
4. **Nunca te auto-apruebes.** No muevas tareas a `Done` ni commitees sin el OK explícito del usuario. Tampoco uses `--force` para cerrar con criterios sin marcar salvo que el usuario lo pida.
5. **Las tareas terminadas se quedan en `backlog/tasks/`.** No las archives, borres ni ejecutes `backlog cleanup` salvo que el usuario lo pida.

### Qué va en cada sección

- **Description** (`-d`): el **porqué**, con 📌 TLDR, 🎯 Contexto funcional y ⚙️ Contexto técnico. Sin pasos de implementación.
- **Acceptance Criteria** (`--ac`, `--check-ac N`): el **qué**, en criterios verificables e independientes.
- **Implementation Plan** (`--plan`): el **cómo**. Se rellena al empezar a ejecutar.
- **Implementation Notes** (`--append-notes`): qué se hizo realmente. Se completa al terminar.
- **Definition of Done** (`--dod`, `--check-dod N`): higiene de cierre (desplegar, lint, tests). No es lo mismo que los criterios de aceptación.

<!-- BACKLOG.MD GUIDELINES START -->
<!-- backlog.md-instructions-version: 2.0.0 -->
## Backlog.md

This project uses Backlog.md for tasks (plans, acceptance criteria, Q&A), drafts, milestones, docs and project decisions.

- `backlog agent-instructions` — Start here for Backlog work.
- `backlog <command> --help` — Commands and options (record changes via CLI only).
<!-- BACKLOG.MD GUIDELINES END -->
