---
id: doc-4
title: Guía Alta de usuario en el NAS
created_date: '2026-04-04T20:59:00Z'
updated_date: '2027-01-01T23:52:51Z'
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

## Paso 2 — Sellar la contraseña y los datos personales

El repositorio es público: el email, los apellidos y la foto van sellados, igual que la contraseña. Cada valor se sella con el nombre de su SealedSecret (scope **strict**):

```bash
echo -n '$argon2id$v=19$m=...<hash-completo>' | ./scripts/encrypt-secret.sh auth authelia-user-passwords-sealed-secret

echo -n '<email>'     | ./scripts/encrypt-secret.sh auth authelia-user-profiles-sealed-secret
echo -n '<apellidos>' | ./scripts/encrypt-secret.sh auth authelia-user-profiles-sealed-secret
echo -n '<url-foto>'  | ./scripts/encrypt-secret.sh auth authelia-user-profiles-sealed-secret
```

La foto es la de Gravatar, `https://2.gravatar.com/avatar/<sha256-del-email>?size=512&d=initials`. Se sella porque ese hash basta para confirmar de quién es el email:

```bash
echo -n '<email>' | shasum -a 256
```

## Paso 3 — Añadir el usuario

En `src/main/kotlin/namespaces/auth/authelia/AutheliaUser.kt`, añadir una entrada con todo lo de esa persona. El nombre de la entrada, en minúsculas, es el nombre de usuario:

```kotlin
  NOMBRE_USUARIO(
      displayname = "Nombre",
      givenName = "Nombre",
      apps = setOf(SsoApp.IMMICH, SsoApp.JELLYFIN),
      groups = listOf(),          // o listOf(ADMINS_GROUP) si es administrador
      locale = "es-ES",
      zoneinfo = "Europe/Madrid",
      sealedPassword = "<valor sellado>",
      sealedEmail = "<valor sellado>",
      sealedFamilyName = "<valor sellado>",
      sealedPicture = "<valor sellado>",
  ),
```

`apps` son las únicas apps en las que podrá entrar con Authelia. Con `emptySet()` no entra en ninguna. Una app que no esté en la lista le responde `access_denied`.

Comprobar con `scripts/golden-master.sh authelia`: solo deben cambiar el usuario y las políticas de sus apps en el ConfigMap, y sus claves nuevas en `authelia-user-passwords-sealed-secret` y `authelia-user-profiles-sealed-secret`.

## Paso 4 — Commit, push y deploy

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

Añadir o quitar la app de `apps` en `AutheliaUser.kt` y desplegar.

Authelia solo comprueba el permiso al iniciar sesión. Para retirar un acceso del todo hay que hacer además, en la propia app:

1. Cerrar las sesiones abiertas del usuario.
2. Desactivar o borrar su cuenta. En Navidrome es imprescindible si tiene contraseña, porque los clientes Subsonic no pasan por Authelia.

Lo que no usa Authelia (Invidious, CouchDB y el mapa de Minecraft) no se controla con `apps`.

## Grupos disponibles

Los grupos no dan acceso a ninguna app: solo deciden el rol dentro de ella.

- `admins` — administrador en Grafana y Securo
- `[]` (sin grupo) — usuario estándar

## Notas

- Los passwords se almacenan como hashes argon2id — Authelia nunca ve la contraseña en texto plano
- El ConfigMap (`users_database.yml`) es público: solo lleva el usuario, el nombre de pila, los grupos, el idioma y la zona horaria. El CI falla si aparece un email personal
