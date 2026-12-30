---
id: doc-11
title: Plugin OIDC de Navidrome
created_date: '2026-12-30T00:46:14Z'
updated_date: '2026-12-30T00:53:44Z'
---
# Plugin OIDC de Navidrome

Navidrome entra con Authelia a través del plugin [oidc-login](https://github.com/navidrome/oidc-plugin). El cliente OIDC está en `Navidrome.kt`; el plugin y su configuración viven en `/data/navidrome/data`, fuera de git. Si se pierde ese directorio, hay que repetir estos pasos.

## Instalar o actualizar el plugin

1. Descargar la versión y comprobar su SHA-256 contra el que publica GitHub:

   ```bash
   gh release download v0.0.2 -R navidrome/oidc-plugin
   gh api repos/navidrome/oidc-plugin/releases/tags/v0.0.2 -q '.assets[]|.name+" "+.digest'
   shasum -a 256 oidc-login.ndp
   ```

2. Copiarlo con `kubectl cp` fuera de `plugins/` y volver a comprobar el hash. Por la entrada estándar de `kubectl exec -i` llegó cortado a 96 KB.

   ```bash
   POD=$(kubectl get pods -n media -o name | grep navidrome | cut -d/ -f2)
   kubectl cp oidc-login.ndp "media/$POD:/data/oidc-login.ndp.new"
   kubectl exec -n media "$POD" -- sha256sum /data/oidc-login.ndp.new
   ```

3. Moverlo a su sitio y reiniciar. El nombre del fichero es el ID del plugin y forma parte del redirect: no se puede cambiar.

   ```bash
   kubectl exec -n media "$POD" -- mv /data/oidc-login.ndp.new /data/plugins/oidc-login.ndp
   kubectl rollout restart -n media deploy/navidrome
   ```

## Configurarlo

En la web de Navidrome, como admin: Settings → Plugins → OIDC Login.

| Campo | Valor |
|---|---|
| ID | `authelia` |
| Button Label | `Sign in with Authelia` |
| Issuer URL | `https://auth.danielramos.me` |
| Client ID | `navidrome` |
| Client Secret | vacío: es un cliente público con PKCE |
| Allow all users | activado: entra cualquier usuario de Authelia |
| Link existing users | activado |
| Create new users | activado; los usuarios nuevos nunca son admin |
| Limit network access | activado, solo `auth.danielramos.me` |

Guardar y activar el plugin arriba del todo.

## Dar acceso a otro usuario

Basta con que exista en Authelia. En su primer login, Navidrome lo enlaza con el usuario que tenga el mismo username o, si no hay ninguno, lo crea.

A los usuarios creados así Navidrome les genera una contraseña que nadie conoce. Para usar una app de Subsonic, tienen que ponerse una en su perfil.

## Si Authelia no funciona

El formulario de contraseña está oculto con `ND_HIDEPASSWORDLOGIN`, pero sigue en <https://music.danielramos.me/app/#/login?password>. Las apps que usan la API de Subsonic, como Arpeggi, no pasan por OIDC y siguen con la contraseña de Navidrome.
