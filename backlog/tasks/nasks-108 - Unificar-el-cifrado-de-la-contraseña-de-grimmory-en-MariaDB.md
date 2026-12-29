---
id: NASKS-108
title: Unificar el cifrado de la contraseña de grimmory en MariaDB
status: Done
assignee: []
created_date: 2026-11-29 17:00
labels:
  - kotlin-migration-review
  - mariadb
  - sealed-secrets
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

La contraseña de BD de grimmory está sellada dos veces por separado: una para el Job que crea el usuario en MariaDB y otra para el secreto de la app. Se unifica copiando el mismo texto cifrado cluster-wide en los dos lados, y se documenta la regla para las altas nuevas.

## 🎯 Contexto funcional

En la migración a cdk8s (Kotlin) cada contraseña de usuario de BD tendrá una sola fuente de verdad: el mismo SealedSecret cluster-wide alimenta el Job `<db>-create-user-<user>-sealed-secret` (clave `USER_PASSWORD`) y el secreto de la app `<app>-shared-sealed-secret`. En los 11 pares de Postgres el cifrado ya es idéntico. grimmory (MariaDB) es la excepción, y sin unificarlo el golden master no cuadraría.

## ⚙️ Contexto técnico

- `databases/mariadb-create-user-grimmory-sealed-secret` (`USER_PASSWORD`) ← `lib/databases/mariadb/mariadb.secrets.json` `.userGrimmory`
- `media/grimmory-shared-sealed-secret` (`DATABASE_PASSWORD`) ← `lib/media/grimmory/grimmory.secrets.json` `.shared.DATABASE_PASSWORD`

Los dos son cluster-wide, así que el mismo texto cifrado vale con cualquier nombre y namespace. No hace falta volver a sellar: el contenido descifrado no cambia, solo su representación cifrada. Antes de tocar nada se comprueba por hash que los dos `Secret` descifrados son iguales.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Comprobado por hash, sin exponer el valor, que los dos Secrets descifran a la misma contraseña
- [x] #2 `grimmory-shared-sealed-secret` usa el mismo texto cifrado que `mariadb-create-user-grimmory-sealed-secret`
- [x] #3 Tras el despliegue los hashes siguen coincidiendo y grimmory conecta a MariaDB sin errores de autenticación
- [x] #4 La skill `add-new-ddbb-user` documenta que la contraseña se sella una sola vez (cluster-wide) y que el mismo texto cifrado se usa en los dos secretos
<!-- AC:END -->
