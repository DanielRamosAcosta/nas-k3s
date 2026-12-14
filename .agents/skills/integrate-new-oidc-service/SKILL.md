---
name: integrate-new-oidc-service
description: Integrate a new service with Authelia via OpenID Connect (OIDC). Use when the user wants to add SSO, OIDC login, or Authelia authentication to a new service.
---

# /integrate-new-oidc-service

Integrar un nuevo servicio con Authelia via OIDC. Sigue todos los pasos en orden.

El usuario debe haberte dicho el nombre del servicio que quiere integrar (p.ej. `synapse`, `grafana`, `gitea`). Si no lo ha dicho, pregúntalo antes de empezar.

## Paso 1 — Buscar la guía oficial de Authelia para el servicio

Usa el CLI de GitHub para buscar si existe una guía de integración OIDC para ese servicio:

```bash
gh api "repos/authelia/authelia/git/trees/master?recursive=1" \
  --jq '.tree[] | select(.path | test("integration/openid-connect/clients/<nombre-servicio>"; "i")) | .path'
```

Sustituye `<nombre-servicio>` por el nombre del servicio en minúsculas (p.ej. `synapse`, `grafana`).

**Si no se encuentra ningún resultado:** detente y reporta al usuario que Authelia no tiene una guía oficial para ese servicio. Muestra la lista completa de servicios soportados ejecutando:

```bash
gh api "repos/authelia/authelia/git/trees/master?recursive=1" \
  --jq '[.tree[] | select(.path | test("integration/openid-connect/clients/[^/]+/index.md")) | (.path | split("/")[5])] | sort | .[]'
```

Pregunta al usuario si quiere intentarlo con un nombre alternativo o proceder de forma manual.

**Si se encuentra la guía:** descárgala en el siguiente paso.

## Paso 2 — Descargar y leer la guía

```bash
gh api "repos/authelia/authelia/contents/docs/content/integration/openid-connect/clients/<nombre-servicio>/index.md" \
  --jq '.content' | base64 -d
```

Lee el contenido completo. Extrae y anota:

- **Todas** las `redirect_uris` que requiere el servicio — algunas apps tienen múltiples (p.ej. Immich tiene `/auth/login`, `/user-settings` y `app.immich:///oauth-callback` para la app móvil). Cópialas todas.
- El valor exacto de `token_endpoint_auth_method` — **no asumas `client_secret_basic`**, cada servicio especifica el suyo (`client_secret_post`, `client_secret_basic`, etc.).
- El formato de `issuer` / `issuerUrl` que espera el servicio — algunos quieren la URL base (`https://auth.domain.com`) y otros la URL de discovery completa (`https://auth.domain.com/.well-known/openid-configuration`).
- Los `scopes` necesarios.
- El bloque de configuración para Authelia (`configuration.yml`).
- El bloque de configuración para el servicio (`homeserver.yaml`, GUI, o el que corresponda).
- Cualquier restricción de `authorization_policy` o `attribute_requirements` que recomiende la guía.

## Paso 3 — Leer la guía de generación de credenciales

Lee la sección "How do I generate a client identifier or client secret?" del FAQ de OIDC de Authelia:

```bash
gh api "repos/authelia/authelia/contents/docs/content/integration/openid-connect/frequently-asked-questions.md" \
  --jq '.content' | base64 -d | sed -n '/### How do I generate a client identifier or client secret/,/^### /p'
```

Las reglas clave que debes aplicar:

1. **Client ID**: en este proyecto es el slug del servicio en minúsculas (p. ej. `immich`, `argocd-cli`), público y en claro. El `client_id` no es secreto en OAuth2 (viaja en la URL de `/authorize`); Authelia solo exige que sea único y RFC3986.
2. **Client Secret**: se genera en texto plano, se hashea con PBKDF2-SHA512. Authelia almacena el hash; el servicio usa el texto plano.
3. El ID y el secret deben ser únicos por cliente.

## Paso 4 — Elegir el Client ID

El `client_id` es el slug del servicio en minúsculas (el mismo `name` que su `NasApp`). No se genera ni se sella: se escribe en claro en el `OidcClient` de la app y en la config del servicio. Comprueba que no lo usa ya otro cliente (`grep -rn 'clientId = ' src/main/kotlin`).

## Paso 5 — Generar y hashear el Client Secret

Genera el secret (texto plano) y su hash PBKDF2, redirigiendo cada valor a su propio fichero temporal. **Ningún valor debe aparecer en el contexto de Claude.**

```bash
# 1. Texto plano del secret, parseado y sin newline (ver la nota sobre la salida de `authelia crypto` en Notas importantes)
kubectl exec -n auth deploy/authelia -- authelia crypto rand --length 72 --charset rfc3986 \
  | tail -1 | sed 's/.*: //' | tr -d '\n' > /tmp/oidc_secret_plain.txt

# 2. Hash PBKDF2 a partir del texto plano.
#    OJO: esta versión de Authelia NO tiene flag `--stdin`. Se usa `--password "$(cat ...)"`
#    (el valor lo expande el shell, así que no aparece en el contexto) + `--no-confirm`.
#    La salida trae `Digest: <hash>`; se extrae con grep/sed.
kubectl exec -i -n auth deploy/authelia -- \
  authelia crypto hash generate pbkdf2 --variant sha512 --no-confirm \
  --password "$(cat /tmp/oidc_secret_plain.txt)" \
  | grep -i 'digest' | sed -E 's/^Digest:[[:space:]]*//' | tr -d '\n' > /tmp/oidc_secret_hash.txt
# Sanity check sin exponer el valor:
echo "hash prefix: $(cut -c1-14 /tmp/oidc_secret_hash.txt)"   # debe ser $pbkdf2-sha512
```

- `/tmp/oidc_secret_plain.txt` → texto plano → se cifrará con kubeseal para el secreto del **servicio**
- `/tmp/oidc_secret_hash.txt` → hash `$pbkdf2-sha512$...` → va en la config de **Authelia** como `client_secret`

**Nunca hagas `cat` de estos ficheros para mostrar su contenido en el contexto.** Para validar usa `wc -c` (longitud) o `cut -c1-N` (prefijo no sensible), nunca el valor completo.

## Paso 6 — Declarar el cliente en la app

### Cliente OIDC (lo recoge Authelia)

Cada app declara sus propios clientes: la app implementa `UsesSso` y Authelia recoge los `oidcClients` de todas las apps del render (ordenados por `clientName`). No se edita ningún fichero de Authelia salvo el enum del digest (Paso 7).

```kotlin
object NombreApp : NasApp("nombreapp", Namespace.MEDIA), UsesSso {
  private val host = PublicHost("nombreapp")

  private val oidcClient =
      OidcClient(
          clientId = "nombreapp",
          clientName = "Nombre Visible",
          clientSecret = sealed(OidcClientCredential.NOMBREAPP_CLIENT_SECRET_DIGEST),
          consentMode = "implicit",
          // COPIAR TODAS las redirect URIs que liste la guía, incluyendo las de apps móviles
          redirectUris = listOf("${host.url}/<redirect-path>"),
          scopes = listOf("openid", "profile", "email"),
          tokenEndpointAuthMethod = "client_secret_post", // copiar de la guía
      )

  override val oidcClients = listOf(oidcClient)
  // ...
}
```

- `sealed(...)` escribe `{{ env `IDENTITY_PROVIDERS_OIDC_CLIENTS_<ENTRADA>` }}` en la config de Authelia: el digest **nunca** va en claro, Authelia lo lee de su SealedSecret.
- `requirePkce`, `pkceChallengeMethod`, `claimsPolicy`, `customScopes`… solo si la guía los pide. Lo que no se pone toma el valor por defecto de Authelia.
- Ejemplos reales: `Immich.kt`, `Grafana.kt`, `ArgoCd.kt` (cliente público + `claimsPolicy`).

### Config del servicio

Replica el bloque de configuración de la guía. El `client_id` (el slug) va en claro en la config o en las variables del servicio. El `client_secret` llega al pod vía SealedSecret como variable de entorno; si el servicio solo lo lee de un fichero, usa `RenderTemplates` con `templateVar(...)` (ver `Authelia.kt`, `FacturaScripts.kt`).

## Paso 7 — Cifrar credenciales y añadirlas a los enums de secretos

Hay que cifrar **dos valores** (el `client_id` va en claro, no se cifra):

| Valor | Destino |
|---|---|
| `client_secret` (hash) | `OidcClientCredential` en `src/main/kotlin/namespaces/auth/authelia/Secrets.kt` → SealedSecret `authelia-sealed-secret` (namespace `auth`) |
| `client_secret` (texto plano) | enum `<App>Secret` en el `Secrets.kt` de la app → normalmente `<app>-sealed-secret` en su namespace |

> **Nombres de los SealedSecret:** el scope strict ata el valor cifrado a `namespace` + nombre, así que tienen que ser **exactos**. `SealedSecret(XSecret.entries)` en el `declare` o en `Env { }` de un workload `<app>` emite `<app>-sealed-secret`. Comprueba el nombre real con `./gradlew -q synth && ls dist/<app> | grep SealedSecret` antes de cifrar.

> **Quita el newline al cifrar.** `encrypt-secret.sh` cifra exactamente lo que recibe por stdin; pasa los ficheros con `tr -d '\n'`.

### 7a — Cifrar para el servicio (scope strict, namespace del servicio)

```bash
tr -d '\n' < /tmp/oidc_secret_plain.txt | ./scripts/encrypt-secret.sh <namespace-servicio> <nombre-sealed-secret> > /tmp/sealed_svc_client_secret.txt
```

### 7b — Cifrar para Authelia (scope strict, namespace `auth`)

```bash
tr -d '\n' < /tmp/oidc_secret_hash.txt | ./scripts/encrypt-secret.sh auth authelia-sealed-secret > /tmp/sealed_auth_client_hash.txt
```

### 7c — Añadir las entradas a los enums

Los valores cifrados (`AgC...`) son seguros de commitear y mostrar. Añade una entrada a cada enum con su contenido:

```kotlin
// src/main/kotlin/namespaces/<categoria>/<app>/Secrets.kt
internal enum class NombreAppSecret(override val ciphertext: String) : SealedKey {
  OIDC_CLIENT_SECRET(      // el nombre de la entrada es la variable de entorno que recibe el pod
      "<contenido de /tmp/sealed_svc_client_secret.txt>"
  ),
}

// src/main/kotlin/namespaces/auth/authelia/Secrets.kt
enum class OidcClientCredential(override val ciphertext: String) : SealedKey {
  // ...
  NOMBREAPP_CLIENT_SECRET_DIGEST(
      "<contenido de /tmp/sealed_auth_client_hash.txt>"
  ),
}
```

### 7d — Verificar el render

```bash
./gradlew -q spotlessApply
scripts/golden-master.sh authelia <app>
```

Los únicos ❌ esperados: en `authelia`, el cliente nuevo en `ConfigMap-authelia-configuration-yml` y la clave `IDENTITY_PROVIDERS_OIDC_CLIENTS_<ENTRADA>` en su SealedSecret; en la app, su SealedSecret y la config OIDC.

## Paso 8 — Limpiar ficheros temporales

Una vez que todos los valores estén en sus destinos (los `Secrets.kt` del servicio y de Authelia), elimina **todos** los ficheros temporales:

```bash
rm -f /tmp/oidc_secret_plain.txt /tmp/oidc_secret_hash.txt \
      /tmp/sealed_svc_client_secret.txt /tmp/sealed_auth_client_hash.txt
```

**Este paso es obligatorio.** No des la integración por finalizada sin haberlos borrado.

## Notas importantes

- **Las contraseñas y secrets en claro nunca deben aparecer en el contexto de Claude.** Siempre redirige a fichero; solo el valor ya cifrado (`AgC...`) se lee y se pega. Para validar usa `wc -c` o `cut -c1-N`, nunca el valor completo.
- **Genera los secretos con el pod del clúster (`kubectl exec deploy/authelia`), no con `docker run` local** — misma versión que los consume, sin imagen local.
- **El `kubectl exec` puede requerir aprobación del usuario** (target compartido). Si se deniega, pide aprobación; no es un fallo del comando.
- **La salida de `authelia crypto` no es cruda:** trae `Random Value:` / `Digest:` y un warning `Defaulted container ...` en stderr. Extrae el valor (`tail -1 | sed 's/.*: //'` o `grep -i digest | sed ...`) y haz `tr -d '\n'` antes de usarlo o cifrarlo.
- **`authelia crypto hash generate pbkdf2` no tiene `--stdin`** en la versión desplegada: usa `--no-confirm --password "$(cat fichero)"` (el shell expande el valor, no entra en el contexto).
- **Quita el `\n` (`tr -d '\n'`) antes de `encrypt-secret.sh`** — cifra exactamente lo que recibe; un newline residual corrompe el secreto.
- **Verifica con `scripts/golden-master.sh authelia <app>`** que solo cambian el cliente y los SealedSecret esperados antes de dar por terminada la integración.
- **Borra todos los ficheros temporales** al terminar. Si el proceso se interrumpe, asegúrate de limpiarlos antes de salir.
- En Authelia se almacena el **hash** del secret; en el servicio se usa el **texto plano** (que llega al pod vía SealedSecret como env var).
- El `client_id` es el slug del servicio, en claro en los dos lados. El `client_secret` **nunca se hardcodea**: el `OidcClient` lo referencia con `sealed(OidcClientCredential.X)` y su digest va en el SealedSecret de Authelia.
- **`token_endpoint_auth_method`**: copia siempre el valor que indique la guía del servicio (`client_secret_post` o `client_secret_basic`). No asumas ninguno por defecto.
- **Redirect URIs**: copia **todas** las que liste la guía. Los clientes móviles añaden URIs con esquemas propios (`app.nombre:///...`).
- **Formato del issuer**: comprueba si el servicio espera la URL base o la URL completa de discovery (`/.well-known/openid-configuration`). La guía lo especifica.
- **`consentMode = "implicit"`**: es lo que usan todas las apps; salta la pantalla de consentimiento.
- Si la guía menciona `pkce_challenge_method: 'S256'`, pon `pkceChallengeMethod = "S256"` en el `OidcClient` y asegúrate de que el servicio también lo soporta.
- Si la guía menciona `attribute_requirements` (grupos), verifica que el grupo exista en Authelia antes de aplicarlo.
