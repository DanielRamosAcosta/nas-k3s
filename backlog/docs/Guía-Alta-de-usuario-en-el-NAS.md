---
id: doc-4
title: Guía Alta de usuario en el NAS
created_date: '2026-04-04T20:59:00Z'
updated_date: '2027-01-01T15:33:35Z'
---
## Requisitos previos

- Acceso al cluster k3s (kubectl configurado)
- Docker instalado (para generar hashes de contraseña)
- Puerto del cluster redirigido si se trabaja en remoto

## Paso 1 — Generar el hash de la contraseña

```bash
docker run --rm -it authelia/authelia:latest authelia crypto hash generate argon2
```

Esto devuelve un hash tipo `$argon2id$v=19$m=65536,t=3,p=4$...`. Cópialo.

> Para generar una contraseña aleatoria directamente:
> ```bash
> docker run --rm authelia/authelia:latest \
>   authelia crypto hash generate argon2 --random --random.length 64 --random.charset alphanumeric
> ```

## Paso 2 — Encriptar el hash como SealedSecret

```bash
echo -n '$argon2id$v=19$m=...<hash-completo>' | ./scripts/encrypt-secret.sh auth authelia-user-passwords-sealed-secret
```

Scope **strict** (namespace `auth`, nombre `authelia-user-passwords-sealed-secret`).

## Paso 3 — Añadir la contraseña sellada

En `src/main/kotlin/namespaces/auth/authelia/Secrets.kt`, añadir una entrada a `AutheliaUserPassword` con el valor encriptado del paso 2. La convención es `USER_<NOMBRE_EN_MAYUSCULAS>_PASSWORD`:

```kotlin
internal enum class AutheliaUserPassword(override val ciphertext: String) : SealedKey {
  // ...
  USER_NOMBRE_USUARIO_PASSWORD(
      "<valor-encriptado-del-paso-2>"
  ),
}
```

## Paso 4 — Añadir el usuario

En `src/main/kotlin/namespaces/auth/authelia/AutheliaUsers.kt`, añadir una entrada a `AutheliaUser`. El nombre de la entrada, en minúsculas, es el nombre de usuario:

```kotlin
  NOMBRE_USUARIO(
      displayname = "Nombre",
      apps = setOf(SsoApp.IMMICH, SsoApp.JELLYFIN),
      email = "email@example.com",
      familyName = "Apellido",
      givenName = "Nombre",
      groups = listOf(),          // o listOf(ADMINS_GROUP) si es administrador
      locale = "es-ES",
      password = AutheliaUserPassword.USER_NOMBRE_USUARIO_PASSWORD,
      picture = "https://2.gravatar.com/avatar/<sha256-del-email>?size=512&d=initials",
      zoneinfo = "Europe/Madrid",
  ),
```

`apps` son las únicas apps en las que podrá entrar con Authelia. Con `emptySet()` no entra en ninguna. Una app que no esté en la lista le responde `access_denied`.

Comprobar con `scripts/golden-master.sh authelia`: solo deben cambiar el usuario y las políticas de sus apps en el ConfigMap, y la clave nueva en `authelia-user-passwords-sealed-secret`.

## Paso 5 — Commit, push y deploy

Seguir el flujo GitOps habitual: PR → CI verde → squash merge → ArgoCD sincroniza.

## Servicios y auto-provisioning

Una vez creado el usuario en Authelia, el comportamiento en cada servicio que tenga en `apps` es:

| Servicio | Auto-provisioning | Notas |
|----------|-------------------|-------|
| **Immich** (photos) | Sí | `autoRegister: true` — el usuario se crea al hacer login por primera vez |
| **Grafana** | Sí | Auto-provisiona y asigna rol según groups: `admins` → Admin, si no → Viewer |
| **Jellyfin** (media) | No | Crear usuario manualmente desde la UI de Jellyfin |
| **SFTPGo** (cloud) | No | Crear usuario en `/web/admin`, sin contraseña: grupo principal `default`, carpeta `/srv/sftpgo/<usuario>`, el siguiente UID libre y GID 100 |
| **Grimmory** (books) | Sí | Se crea en el primer login, con los permisos por defecto de Settings → OIDC y acceso solo a la biblioteca Compartida |
| **ArgoCD** | Sí | Pero solo usuarios del grupo `admins` deberían tener acceso |

## Dar o retirar el acceso a una app

Añadir o quitar la app de `apps` en `AutheliaUsers.kt` y desplegar.

Authelia solo comprueba el permiso al iniciar sesión. Para retirar un acceso del todo hay que hacer además, en la propia app:

1. Cerrar las sesiones abiertas del usuario.
2. Desactivar o borrar su cuenta. En Navidrome es imprescindible si tiene contraseña, porque los clientes Subsonic no pasan por Authelia.

Lo que no usa Authelia (Invidious, CouchDB y el mapa de Minecraft) no se controla con `apps`.

## Grupos disponibles

Los grupos no dan acceso a ninguna app: solo deciden el rol dentro de ella.

- `admins` — administrador en Grafana y Securo
- `[]` (sin grupo) — usuario estándar

## Notas

- El `picture` se genera con Gravatar: `https://2.gravatar.com/avatar/<md5-del-email>?size=512&d=initials`
- Para calcular el md5: `echo -n 'email@example.com' | md5`
- Los passwords se almacenan como hashes argon2id — Authelia nunca ve la contraseña en texto plano
- El ConfigMap (`users_database.yml`) es público en git; solo los hashes están encriptados como SealedSecret
