---
name: add-new-ddbb-user
description: Add a new Postgres logical database + user to the shared cluster Postgres. Use when the user wants to onboard a new app that needs its own database, or asks to create a DB/user for a service.
---

# /add-new-ddbb-user

Añadir un nuevo usuario y base de datos lógica al Postgres compartido del clúster. Sigue todos los pasos en orden.

El usuario te debe haber dicho el nombre de la app (se usa como nombre de usuario y de base de datos). Si no lo ha dicho, pregúntalo antes de empezar.

## Regla: la contraseña se sella una sola vez

La contraseña de un usuario de BD tiene **una única fuente de verdad**: se sella **una sola vez**, en ámbito **cluster-wide**, y vive en la entrada del enum `PostgresUser`. De ahí salen sus dos copias, ambas con la clave `USER_PASSWORD`:

- `postgres-create-user-<user>-sealed-secret`: la consume el Job que crea el usuario en la BD.
- `<app>-shared-sealed-secret`: la consume la app, que la lee en la variable que espere.

**Nunca se sella dos veces**: cada sellado produce un texto cifrado distinto y las dos copias dejarían de coincidir. El DSL ya lo garantiza (las dos salen del mismo `PostgresUser`); no copies el texto cifrado a mano a otro sitio. Para MariaDB es igual, con `MariaDbUser` y `MariaDb.login(...)`.

## Paso 1 — Generar contraseña y cifrar en un solo pipeline

**Nunca imprimas ni captures la contraseña en claro — ni en stdout, ni en el contexto de Claude.**

Genera, cifra y borra en un único pipeline:

```bash
openssl rand -hex 32 > /tmp/dbpass.txt && \
  cat /tmp/dbpass.txt | ./scripts/encrypt-secret.sh --cluster-wide && \
  rm -f /tmp/dbpass.txt
```

Solo el valor cifrado (`AgC...`) aparece en stdout. Ese es el valor a guardar: es seguro commitearlo y mostrarlo.

## Paso 2 — Añadir el usuario a `PostgresUser`

Edita `src/main/kotlin/namespaces/databases/postgres/PostgresUser.kt` y añade una entrada al enum con el valor cifrado. El nombre de la entrada, en minúsculas, es el nombre del rol y de la base de datos:

```kotlin
enum class PostgresUser(override val sealedPassword: String) : DatabaseUser {
  // ...
  NOMBREAPP(
      "<valor-cifrado-AgC...>"
  ),
}
```

No hay que registrarlo en ningún otro sitio: `Postgres` emite un Job `postgres-create-user-<nombreapp>-<huella>` (con su SealedSecret) por cada entrada del enum.

## Paso 3 — Conectar la app

En el `declare` de la app, pide su login y emite su copia de la contraseña. Después, inyéctala en la variable que espera la app:

```kotlin
override fun AppScope.declare(cluster: Cluster) {
  val db = Postgres.login(PostgresUser.NOMBREAPP)
  val dbPassword = SealedSecret(db.password())   // <app>-shared-sealed-secret, clave USER_PASSWORD

  Deployment {
    Container(Images.NOMBREAPP) {
      Env {
        Variables(
            "DB_HOST" to db.host,
            "DB_PORT" to db.port,
            "DB_NAME" to db.name,
            "DB_USER" to db.username,
        )
        "DB_PASSWORD" from dbPassword
      }
    }
  }
}
```

`Postgres.login` solo acepta un `PostgresUser`, así que no se puede conectar una app de Postgres a un usuario de MariaDB por error. Ejemplo real: `src/main/kotlin/namespaces/media/immich/Immich.kt`.

## Paso 4 — Comprobar el resultado

```bash
scripts/golden-master.sh postgres <nombreapp>
```

Las dos apps deben salir ❌ solo con lo esperado: en `postgres`, el Job `postgres-create-user-<nombreapp>-<huella>` y su SealedSecret nuevos; en la app, su `<app>-shared-sealed-secret` y la variable de la contraseña. Cualquier otro diff es un error.

## Notas sobre el script de creación

El script `src/main/resources/databases/postgres/create-user.sh` crea el rol, la base de datos y configura permisos de forma idempotente:
- Si el rol ya existe, no lo toca.
- Si la base de datos ya existe, sale sin hacer nada más.
- La DB se crea con `ENCODING 'UTF8' LC_COLLATE 'C' LC_CTYPE 'C' TEMPLATE template0` — configuración correcta para cualquier app.

El Job se ejecuta automáticamente cuando Argo CD sincroniza la app `postgres`.

## Resultado esperado

Cuando Argo CD sincronice, el Job `postgres-create-user-<nombreapp>-<huella>` correrá y dejará el rol y la base de datos listos en Postgres. La app recibe la contraseña desde su `<app>-shared-sealed-secret`, con el mismo texto cifrado que usó el Job.
