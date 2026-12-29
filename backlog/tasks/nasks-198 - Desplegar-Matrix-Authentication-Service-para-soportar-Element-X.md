---
id: NASKS-198
title: Desplegar Matrix Authentication Service para soportar Element X
status: Done
assignee: []
created_date: 2026-12-29 10:35
labels:
  - matrix
  - synapse
  - oidc
  - authelia
  - communications
dependencies:
  - NASKS-64
  - NASKS-66
references:
  - https://element-hq.github.io/matrix-authentication-service/setup/migration.html
  - https://element-hq.github.io/matrix-authentication-service/setup/sso.html
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Desplegar Matrix Authentication Service (MAS) entre Synapse y Authelia, y migrar a él los usuarios y sesiones actuales, para poder iniciar sesión con Element X sin renunciar al SSO.

## 🎯 Contexto funcional

Element X rechaza `matrix.danielramos.me` con el error «Servidor no compatible: el servidor base seleccionado no admite el inicio de sesión usando contraseña ni OAuth».

La app solo admite login por contraseña o por el OAuth nativo de Matrix, y Synapse no ofrece ninguno de los dos: la contraseña está desactivada a propósito y Authelia se expone a los clientes como el SSO antiguo (`m.login.sso`). MAS aporta el OAuth nativo y delega la autenticación en Authelia.

Alternativas descartadas:

- **Activar la contraseña en Synapse**: el login se saltaría Authelia en un servicio expuesto a internet.
- **Usar solo clientes con SSO antiguo** (p. ej. Element Web): no requiere cambios, pero no da soporte a Element X. Sirve mientras tanto.

## ⚙️ Contexto técnico

### Diagnóstico (2026-12-29)

- `GET /_matrix/client/v3/login` anuncia `m.login.sso` (Authelia), `m.login.token` y `m.login.application_service`.
- `GET /_matrix/client/v1/auth_metadata` devuelve 404: no hay OAuth nativo.
- `Matrix.kt` fija `PasswordConfig(enabled = false)`.
- Synapse está en la 1.167.1.

### Piezas

- **MAS**: servicio nuevo con su BBDD y usuario en el Postgres compartido (skill `add-new-ddbb-user`), secretos sellados, imagen en `Versions.kt` y host público.
- **Authelia**: cliente OIDC para MAS, con redirect URI `https://<host de MAS>/upstream/callback/<id del provider>`. Sustituye al cliente `synapse` actual, que se retira al terminar.
- **Synapse**: delegar la autenticación en MAS y retirar la configuración de `oidc_providers`.
- **Traefik**: enrutar a MAS los endpoints de compatibilidad de login, logout y refresh de `matrix.danielramos.me`; el resto sigue yendo a Synapse.
- **Bridge de WhatsApp**: con MAS desaparece `m.login.application_service`, que usan los bridges cifrados para crear dispositivos. Hay que activar `encryption.msc4190` en mautrix. Requiere Synapse 1.141.0 o posterior (se cumple).

### Migración

1. Configurar en MAS el provider de Authelia con `synapse_idp_id: oidc-authelia` (Synapse antepone `oidc-` al `idp_id` actual, `authelia`) y el localpart desde `preferred_username`, para enlazar los usuarios existentes.
2. Ejecutar `mas-cli syn2mas check`, que no requiere parar Synapse, y resolver los errores.
3. Hacer un backup solo de la BBDD de Synapse.
4. Parar Synapse por git (`replicas = 0`, porque selfHeal revierte un `kubectl scale`), con MAS configurado pero sin arrancar.
5. Ejecutar `mas-cli syn2mas migrate`.
6. Arrancar MAS y Synapse con la autenticación delegada.

### A resolver en el plan

- El host público de MAS.
- Cómo ejecutar `mas-cli` dentro del clúster con acceso a ambas configuraciones y BBDD.
- La vuelta atrás: qué restaurar y hasta qué momento es posible sin perder mensajes nuevos.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Se puede iniciar sesión en Element X (iOS) en `matrix.danielramos.me` a través de Authelia
- [x] #2 El usuario existente conserva su Matrix ID, sus salas y su historial tras la migración con `syn2mas`, sin crear una cuenta duplicada
- [x] #3 El login por contraseña sigue desactivado: Authelia es la única forma de entrar
- [x] #4 Los clientes con el SSO antiguo (p. ej. Element Web) siguen pudiendo iniciar sesión
- [x] #5 El bridge de WhatsApp sigue enviando y recibiendo mensajes en salas cifradas, con `encryption.msc4190` activado
- [x] #6 Antes de migrar hay un backup de la BBDD de Synapse y un procedimiento de vuelta atrás documentado
- [x] #7 MAS queda declarado en Kotlin, con su propia BBDD en Postgres y sus secretos sellados
<!-- AC:END -->

## Definition of Done
<!-- DOD:BEGIN -->
- [x] #1 desplegar con /deploy
<!-- DOD:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Cinco fases secuenciales, sin adelantar código de la siguiente. Cada despliegue es una PR propia con `/deploy`, precedida de `./gradlew spotlessApply detekt test` y `scripts/golden-master.sh`. Los logs se miran en Loki, no con `kubectl logs`.

### Decisiones

- **MAS vive dentro de la app `Matrix`** (purpose `mas`), como el bridge: comparte secretos y red con Synapse. Imagen `ghcr.io/element-hq/matrix-authentication-service:1.31.1`, uid 65532, sin shell.
- **Host público: `matrix-auth.danielramos.me`** (Recomendado: describe su función y no se confunde con `auth`, que es Authelia). El Matrix ID no cambia.
- **Sin `RenderTemplates`**: MAS lee todos sus secretos de fichero (`password_file`, `secret_file`, `client_secret_file`, `encryption_file`, `key_file`).
- **La migración se lanza con CronJobs manuales** (`Schedule.manual`), como `postgres-restore`. Se borran en el corte.

### Fase 0 — Preparación

1. Con tu OK: copiar este plan a la tarea, pasarla a `In Progress` y crear una rama desde `main` actualizado.

### Fase 1 — Bridge sin login de appservice

2. En `BridgeConfigModel.kt`, añadir `msc4190: Boolean` a `Encryption`; en `Matrix.kt`, ponerlo a `true`. Se puede activar antes de MAS. `registration.yaml` no cambia: su flag solo hace falta con Synapse anterior a 1.141.
3. **Desplegar** con `/deploy`.
4. **Checkpoint:** el bridge arranca sin errores de cifrado en Loki, y un mensaje de prueba va y vuelve entre WhatsApp y Element en una sala cifrada. Si falla, revertir y parar aquí.

### Fase 2 — BBDD de MAS

5. Con la skill `add-new-ddbb-user`, sellar la contraseña y añadir `MAS` a `PostgresUser` (rol y BBDD `mas`).
6. **Desplegar** con `/deploy`.
7. **Checkpoint:** el Job `postgres-create-user-mas` termina bien y la BBDD `mas` existe y está vacía.

### Fase 3 — Configuración de MAS y ensayo (Synapse sigue en marcha)

8. Con la skill `integrate-new-oidc-service`, crear el cliente `matrix-authentication-service`: digest en `OidcClientCredential`, scopes `openid profile email`, `pkceChallengeMethod = "S256"`, auth `client_secret_basic` y redirect `https://matrix-auth.danielramos.me/upstream/callback/<ULID>`. El ULID se genera una vez y ya no cambia. El cliente `synapse` se mantiene. Antes de que la skill borre el texto plano, sellarlo para `matrix-mas-sealed-secret` como `oidc_client_secret`.
9. Generar en ficheros temporales, sellar y borrar el resto, sin mostrar nunca los valores:
   - `matrix-mas-sealed-secret`: `encryption` (`openssl rand -hex 32`) y `rsa.key` (`openssl genrsa 2048`).
   - `matrix-mas-synapse-sealed-secret`: `mas_shared_secret` (`openssl rand -hex 32`), que montarán MAS y Synapse.
   - `matrix-mas-shared-sealed-secret`: la contraseña de BBDD, con `password(purpose = "mas-shared")`; no se sella otra vez.
10. Añadir la imagen a `Versions.kt` y crear `MasConfigModel.kt` con solo lo que difiere del defecto:
    - `http.public_base`; `database` (host, username, database, `password_file`); `secrets` (`encryption_file`, `keys[].key_file`).
    - `passwords`: `enabled: false` y `schemes: [{version: 1, algorithm: bcrypt, unicode_normalization: true}]`. `syn2mas` exige ese esquema aunque la contraseña esté desactivada; no la reactiva.
    - `matrix`: `kind: synapse`, `homeserver: matrix.danielramos.me`, `endpoint` (URL interna de Synapse), `secret_file`.
    - `upstream_oauth2.providers[0]`: `id` (el ULID), `synapse_idp_id: oidc-authelia`, issuer, `client_id`, `client_secret_file`, `token_endpoint_auth_method: client_secret_basic` (obligatorio), `scope: openid profile email`, `fetch_userinfo: true` (Authelia no pone los claims en el ID token), y `claims_imports` con localpart `{{ user.preferred_username }}` en `require`, y nombre y email en `suggest`.
11. En `Matrix.kt`, emitir el ConfigMap `mas.yaml` y tres CronJobs manuales: `syn2mas-check`, `syn2mas-dry-run` y `syn2mas-migrate`. Args: `syn2mas <check | migrate --dry-run | migrate> --config <mas.yaml> --synapse-config <homeserver.yaml>`. Montan ambas configuraciones y los secretos de MAS, cada SealedSecret en un directorio distinto, y reciben `PGPASSWORD` con la contraseña de Synapse. Todavía no hay Deployment de MAS ni se declara su Service: el DSL falla si se declara y no se emite.
12. **Desplegar** con `/deploy`.
13. **Checkpoint:** comprobar que `user_external_ids` de Synapse enlaza tu usuario con `oidc-authelia`; sin ese enlace, MAS rechazaría el login. Después, lanzar `kubectl -n communications create job syn2mas-check-1 --from=cronjob/matrix-syn2mas-check` y, si va bien, el dry run.
    - El `check` sale con 10 si hay errores (bloquean) y con 11 si solo hay avisos: Kubernetes lo marcará como fallido y lo reintentará. Leer los avisos y borrar el Job.
    - El dry run debe acabar bien y vacía las tablas migradas de `mas` (quedan el esquema y el provider, que no estorban). Anotar cuánto tarda.

### Fase 4 — Corte (Matrix no disponible entre los pasos 15 y 19)

14. Crear la rama del paso 15 y, a partir de ella, la del 18, porque ambas tocan `replicas`. Dejar revisado el código de las dos. La PR del 18 se abre contra `main` después de fusionar la del 15 y rebasar.
15. PR con `replicas = 0` en `synapse` y `mautrix-whatsapp`; el bridge se para también para que no pierda mensajes contra un Synapse caído. **Desplegar** con `/deploy`; aquí la verificación correcta es que no quede ningún pod de los dos.
16. Volcar solo la BBDD `synapse`. El pod de Postgres no monta los backups, así que se crea un Job puntual a partir de `postgres-logical-dump`, cambiando con `jq` su comando:
    ```bash
    kubectl -n databases create job synapse-pre-mas --from=cronjob/postgres-logical-dump --dry-run=client -o json \
      | jq '.spec.template.spec.containers[0].command = ["bash", "-c", "set -euo pipefail; f=$LOGICAL_DIR/synapse/synapse-$(date +%Y%m%d-%H%M%S).sql.gz; pg_dump -h $PGHOST -U postgres --clean --if-exists -d synapse | gzip > $f.tmp; gunzip -c $f.tmp | tail -n 10 | grep \"PostgreSQL database dump complete\"; mv $f.tmp $f; ls -lh $f"]' \
      | kubectl create -f -
    ```
    **Checkpoint:** el Job termina bien y muestra el fichero. No seguir sin él. Para repetirlo, borrar antes el Job y los `.tmp` que haya dejado.
17. Lanzar el Job desde `matrix-syn2mas-migrate`. **Checkpoint:** termina bien, y en la BBDD `mas` está tu usuario con un único enlace a Authelia. `homeserver.yaml` sigue siendo el antiguo a propósito: `syn2mas` necesita ver ahí `oidc_providers`.
18. PR del corte:
    - Synapse: quitar `oidc_providers` (es incompatible con MAS y no arrancaría) y añadir `matrix_authentication_service` (`enabled`, `endpoint` interno, `secret_path`). Mantener `password_config.enabled: false`.
    - MAS: Deployment con `Args("server")`, puerto 8080, `MAS_CONFIG`, probes HTTP a `/.well-known/openid-configuration`, Service e IngressRoute en `matrix-auth`.
    - Traefik: `PathRegexp` nuevo en `IngressRouteScope`, que admita otro Service, para enviar a MAS `^/_matrix/client/[^/]+/(login|logout|refresh)` de `matrix.danielramos.me`.
    - Volver a `replicas = 1` y borrar los tres CronJobs, para que nadie repita la migración.
19. **Desplegar** con `/deploy`.
20. **Checkpoint:** `matrix-auth` resuelve por DNS (external-dns lo crea en este despliegue y puede tardar), `/_matrix/client/v1/auth_metadata` responde 200, `/login` lo contesta MAS sin `m.login.password`, y Synapse, MAS y el bridge están sanos.
21. **Prueba contigo:** Element X (iOS) entra con Authelia como `@dani:matrix.danielramos.me` y ve salas e historial; Element Web cierra sesión y vuelve a entrar; WhatsApp funciona en ambos sentidos. Ten a mano la clave de recuperación para leer el historial cifrado en Element X.

### Fase 5 — Limpieza (tras unos días estables)

22. Quitar el cliente OIDC `synapse`, su digest, `OIDC_CLIENT_SECRET` y `registration_shared_secret`, que ya no se usan.
23. **Desplegar** con `/deploy`. **Checkpoint:** repetir los inicios de sesión del paso 21.
24. Escribir las Implementation Notes y pedirte el OK para `Done`.

### Vuelta atrás

- **Antes del paso 19:** no hace falta restaurar nada, porque `syn2mas` no escribe en la BBDD de Synapse. Volver a `replicas = 1` con la configuración antigua.
- **Después del paso 19:** una sola PR que revierta los pasos 18 y 15 a la vez; revertir solo el 18 dejaría `replicas = 0`. Los mensajes nuevos se conservan, porque viven en la BBDD de Synapse. Las sesiones abiertas con MAS tendrán que iniciarse de nuevo. La documentación no cubre este caso: es una deducción.
- **Después de la fase 5:** revertir además la limpieza, porque la configuración antigua necesita el cliente `synapse` y sus secretos.
- **Dump del paso 16:** solo para el caso de que la BBDD de Synapse se dañe; restaurarlo sí perdería los mensajes posteriores.
- **Para reintentar:** con MAS parado y tu OK, `DROP DATABASE mas WITH (FORCE)` y borrar el Job `postgres-create-user-mas`; Argo CD debería recrearlo. Esperar a que termine y comprobar que `mas` existe antes de relanzar `syn2mas`.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado el 2026-12-29 en las PRs #590 a #595 (fases 0 a 4). Dani probó el resultado y dio el OK.

- **Migración:** `syn2mas` migró 10 usuarios y 11 sesiones. `dani` conserva su enlace con Authelia y el bridge, su dispositivo.
- **Caída:** el login estuvo caído unos 12 minutos (11:38–11:50 UTC). Al definir la sección `http` de MAS, `listeners` queda vacío (el valor por defecto solo se aplica si falta toda la sección), así que MAS no abría el 8080 y la sonda de liveness lo reiniciaba. La #595 declara el listener.
- **Cuentas de los agentes:** las otras 9 cuentas no tienen enlace con Authelia y dependen de los tokens migrados (comprobado que 5 de ellas escriben con el suyo). Para darles un token nuevo o crear otra cuenta hay que usar `mas-cli`.
- **Backup previo:** `/cold-data/postgres/backups/logical/synapse/synapse-20261229-113824.sql.gz`. El pruner lo conserva 7 días.
- **Vuelta atrás:** una sola PR que revierta #593, #594 y #595. Las sesiones creadas en MAS se perderían. No se ha probado.

**Fase 5 (limpieza):** hecha aparte, en NASKS-199 (Retirar la configuración OIDC antigua de Synapse). La vuelta atrás exige revertir también la #597.
<!-- SECTION:NOTES:END -->
