---
id: NASKS-203
title: Migrar smtp-relay de Postfix a maddy
status: Done
assignee: []
created_date: '2026-12-31T10:21:13Z'
updated_date: '2026-12-31T11:12:59Z'
field_updated_at:
  status: '2026-12-31T11:12:59.869Z'
  content: '2026-12-31T11:12:59.798Z'
labels:
  - smtp
  - monitoring
dependencies: []
references:
  - https://github.com/foxcpp/maddy/blob/master/docs/reference/targets/queue.md
  - https://github.com/foxcpp/maddy/blob/master/docs/reference/targets/smtp.md
  - >-
    https://github.com/foxcpp/maddy/blob/master/docs/reference/endpoints/openmetrics.md
  - src/main/kotlin/namespaces/system/smtprelay/SmtpRelay.kt
priority: medium
ordinal: 92000
workflow_history:
  - at: '2026-12-31T10:21:13Z'
    status: To Do
  - at: '2026-12-31T10:45:08Z'
    from: To Do
    status: In Progress
  - at: '2026-12-31T11:12:59Z'
    checked: {ac: [1, 2, 3, 5, 6, 7]}
  - at: '2026-12-31T11:12:59Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Sustituir Postfix (`boky/postfix`) por [maddy](https://github.com/foxcpp/maddy) en `smtp-relay`: un único binario con cola en disco, métricas de Prometheus y una configuración más pequeña.

## 🎯 Contexto funcional

`smtp-relay` es el único servicio con las credenciales de Mailgun; Authelia, Grafana, Immich, Seerr y wger envían su correo a través de él. Interesa que el relay siga los mismos principios de permisos mínimos que el resto de apps y que se pueda ver el estado del correo: hoy no hay ninguna alerta, y los paneles leen los logs de Postfix.

La cola persistente es imprescindible: Mailgun puede limitar los envíos durante horas, y en ese tiempo los correos deben conservarse y reintentarse.

### Alternativas descartadas

- **Outbox propio en Postgres**: las apps son de terceros y solo hablan SMTP, así que seguiría haciendo falta un servidor SMTP, además de mantener reintentos, rebotes y limpieza. También ataría el correo a Postgres, y una caída de la base de datos impediría avisar de ella.
- **Relay sin cola** (p. ej. `decke/smtprelay`): perdería correos, o devolvería el error a la app, cuando Mailgun limita los envíos.

## ⚙️ Contexto técnico

- **App**: se mantiene `SmtpRelay` (nombre, Service en el 587 y `Mailer`), para no tocar las apps que lo usan. Entre las apps y el relay no hay TLS (`tls off`): el tráfico no sale del nodo.
- **Configuración de maddy**: endpoint `smtp` → `target.queue` → `target.smtp` hacia Mailgun, con `auth plain` y STARTTLS obligatorio, que es el valor por defecto (`require_tls` está obsoleto y se ignora). Hay que conservar la restricción de dominios remitentes y el tamaño máximo de mensaje actuales.
- **Reintentos**: por defecto `max_tries 20`, `initial_retry_time 5m` y `retry_time_scale 1.25`, unas 23 horas. Con `max_tries 25` son unos 3 días.
- **Permisos**: seguir la sección «Permisos mínimos» de `AGENTS.md` (PR #634). La app ya tiene su entrada en `AppUser`. El dueño de la carpeta de la cola se declara en `hosts/nas/app-directories.nix` del repo `system`.
- **Métricas**: módulo `openmetrics`. `maddy_queue_length` da el tamaño de la cola, sin distinguir nuevos de reintentados. Los nombres reales se miran en `/metrics`: según el código, el contador de aceptados es `maddy_smtp_smtp_completed_transactions`, no el que figura en la documentación.
- **Logs**: no hay métrica de entregas, aplazados ni descartes; se cuentan en Loki con los mensajes `delivered`, `will retry` y `not delivered, permanent error`.
- **Cambio**: hacerlo con la cola de Postfix vacía (`postqueue -p`), porque los formatos de cola no son compatibles.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Probado en local con las restricciones de producción: maddy acepta un correo, lo entrega y conserva la cola al reiniciar
- [x] #2 En producción, smtp-relay usa maddy y cumple los permisos mínimos sin excepciones, tampoco en .trivyignore.yaml
- [x] #3 Las credenciales de Mailgun siguen solo en el relay y el envío a Mailgun exige TLS
- [ ] #4 Authelia, Grafana, Immich, Seerr y wger envían sin credenciales propias, comprobado con un correo real de cada una
- [x] #5 Si Mailgun rechaza temporalmente, los correos se conservan y se reintentan durante unos 3 días
- [x] #6 Hay una alerta si la cola lleva demasiado tiempo sin vaciarse, y avisa por un canal que no es el correo
- [x] #7 Un panel de Grafana muestra el tamaño de la cola y los correos entregados, aplazados y descartados
- [ ] #8 Unas horas después del despliegue, Loki no muestra errores de permisos del relay
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
# NASKS-203 · Migrar smtp-relay de Postfix a maddy

Una fase cada vez: implementar, desplegar si toca, verificar su checkpoint y parar.

## Decisiones
- **Sin TLS entre las apps y el relay (`tls off`)**; hacia Mailgun sigue siendo obligatorio. Es tráfico interno de un solo nodo, wger ya envía sin TLS, y el certificado autofirmado de maddy caduca a los 7 días de arrancar. Además, Grafana no tiene desactivada la verificación del certificado, así que probablemente hoy no puede enviar.
- **Cambio directo**: migrar, enviar un correo de prueba y, si llega, borrar Postfix en el momento.
- **Alerta y panel en Grafana, no en git**, como los demás.
- **Segunda alerta, para correos descartados** (no estaba en los criterios). Ante un rechazo definitivo de Mailgun, maddy borra el correo y solo deja una línea en el log. Según el código de la 0.9.8, una clave caducada (535) cuenta como definitivo, y la alerta de cola no lo vería.

## Fase 0 · Preparación (sin despliegue)
1. `backlog task edit NASKS-203 -s "In Progress"`.
2. Crear una rama desde `origin/main` en un worktree aparte (`git worktree add ../nas-k3s-maddy -b feat/smtp-relay-maddy origin/main`) y **mover** allí el fichero de NASKS-203 (sin seguimiento en git; si se copia, bloquearía el próximo `git pull`). Desde aquí, la tarea se edita solo en el worktree y su fichero va en la PR de la fase 2. Así no se tocan los cambios pendientes de NASKS-149.1, 149.2 y 163.

## Fase 1 · Validar maddy en local (sin despliegue)
1. En el scratchpad, `maddy.conf` con esta forma:
   ```
   state_dir /var/lib/maddy
   hostname smtp-relay
   tls off
   openmetrics tcp://0.0.0.0:9749 { }
   smtp tcp://0.0.0.0:587 {
       max_message_size 25M
       source <DOMAIN> <MAIL_DOMAIN> { deliver_to &mailgun_queue }
       default_source { reject 501 5.1.8 "Sender domain not allowed" }
   }
   target.queue mailgun_queue { target &mailgun  max_tries 25 }   # una directiva por línea
   target.smtp mailgun {
       targets tcp://smtp.eu.mailgun.org:587
       starttls yes
       auth plain <NAS_ADDRESS> {env:RELAYHOST_PASSWORD}
   }
   ```
2. Arrancar un SMTP falso (Mailpit con STARTTLS, un certificado de prueba y usuario y clave inventados) y apuntar `targets` a él. El certificado lleva como SAN el host de `targets`. Solo en la prueba, `target.smtp` lleva `tls_client { root_ca … }` y la cola `initial_retry_time 10s` (por defecto, 5 minutos). Nunca se usa la clave real.
3. Arrancar `docker.io/foxcpp/maddy:0.9.8` con `--user 40041:40041 --cap-drop ALL --security-opt no-new-privileges --read-only --tmpfs /tmp --sysctl net.ipv4.ip_unprivileged_port_start=0`, la config en `/data/maddy.conf` y una carpeta del uid 40041 en `/var/lib/maddy`.
4. **Checkpoint:**
   - un remitente permitido se entrega y otro dominio recibe un 501 (en `RCPT TO`);
   - con Mailpit parado, `maddy_queue_length` sube, sobrevive a reiniciar maddy y vuelve a 0 al recuperarlo;
   - con un SMTP falso que responde `421` tras `DATA`, como hace Mailgun, el correo sigue en la cola y se reintenta;
   - con una clave incorrecta (535), confirmar si se descarta;
   - si el SMTP falso no ofrece STARTTLS, el correo no sale y queda en la cola;
   - anotar los nombres reales de `/metrics` y el texto exacto del log. Ojo: `not delivered` también contiene `delivered`; hay que filtrar por el prefijo (previsiblemente `queue: delivered`).

## Fase 2 · Cambiar el relay
1. `Versions.kt`: `SMTP_RELAY = "docker.io/foxcpp/maddy:0.9.8"`.
2. Nuevo `MaddyConfig.kt` en `smtprelay/`: función que genera `maddy.conf` desde Kotlin con `DOMAIN`, `MAIL_DOMAIN` y `NAS_ADDRESS`.
3. `SmtpRelay.kt`:
   - quitar `RunAsRoot`, `Unprivileged(…)`, `WritableRootFilesystem`, las `Variables` de Postfix y la sonda `healthcheck.sh`;
   - dejar `Port("smtp", 587)` el primero y añadir `MetricsPort(9749)`;
   - montar la config en `/data`, `AppData("maddy")` en `/var/lib/maddy` y `Tmp()`;
   - `StandardProbes(tcp())`, `RECREATE` y el mismo SealedSecret.
4. Actualizar el comentario de `Mailer.kt` (ya no hay STARTTLS) y quitar `smtp-relay` de `.trivyignore.yaml`.
5. `./gradlew spotlessApply detekt test` y `scripts/golden-master.sh`: solo debe cambiar `smtp-relay` (sale con código 1 porque hay diff; es lo esperado).
6. En el NAS, crear la carpeta de la cola antes de desplegar: `sudo install -d -m 0700 -o 40041 -g 40041 /data/smtp-relay/maddy`.
7. **Desplegar** con la skill `/deploy`, **parando entre el CI verde y el merge** para comprobar que `postqueue -p` dice `Mail queue is empty` (si no, esperar) y que `maddy/` sigue siendo de 40041. Si `gh pr merge` da error al borrar la rama (`main` está abierta en el otro checkout), mirar `gh pr view <n> --json state` antes de reintentar.
8. **Checkpoint**, en este orden: pod `Ready` sin reinicios; `up{kubernetes_name="smtp-relay"} == 1`; una invitación real a un álbum de Immich: entregada según Loki y recibida en el buzón; y entonces `maddy_queue_length`, que no existe hasta el primer correo.
9. Comprobar que no entró nada en Postfix durante el corte; vacío es que no imprima nada:
   ```
   sudo find /data/smtp-relay/{active,deferred,incoming,maildrop} -type f
   ```
   Si aparece algún correo, parar y preguntarte: volver un rato a Postfix para entregarlo o darlo por perdido.
10. **Vuelta atrás:** si falla, revertir la PR **conservando el fichero de la tarea** y desplegar; la cola de Postfix sigue en su sitio. Los correos que queden en la de maddy no se trasladan solos.

## Fase 3 · Borrar Postfix (en cuanto llegue el correo de prueba)
1. Con el `find` de 2.9 sin resultados, listar `/data/smtp-relay` y borrar todo salvo `maddy/`.
2. Repo `system`: añadir `smtp-relay = 40041;` a `hosts/nas/app-directories.nix` y hacer commit. **Desplegar** con `make dry-activate-nas` y después `make activate-nas`.
3. **Checkpoint:** `/data/smtp-relay` solo contiene `maddy/` y es de 40041, el pod sigue sano y sale otro correo de prueba.
4. Desde aquí, volver a Postfix sería revertir la PR y el cambio de `system`, y empezar con una cola nueva.

## Fase 4 · Comprobar todas las apps (sin despliegue)
1. Correo real desde cada una: Authelia (verificación de identidad al registrar un segundo factor; el restablecimiento de contraseña está desactivado), Grafana (contacto de prueba, sin guardarlo), Immich y Seerr (botón de prueba) y wger (verificación o restablecimiento).
2. **Checkpoint:** una entrega por app en Loki y los cinco en el buzón. Si una necesita un cambio, va en su propia PR, desde una rama nueva (`git fetch origin && git switch -c <rama> origin/main`), con su paso de **Desplegar** mediante `/deploy`.

## Fase 5 · Alertas y panel (en Grafana)
1. Alerta «Mail Queue Stuck» en `NAS Alerts`, severidad `warning`, umbral `> 0` en Grafana, `for: 2h` y sin datos = alerta:
   ```
   sum(maddy_queue_length) or sum(0 * (up{kubernetes_name="smtp-relay"} == 1))
   ```
   Vale 0 con el relay sano y la cola vacía; solo queda sin datos si el relay está caído.
2. Alerta «Mail Discarded», severidad `warning`, umbral `> 0`, sobre Loki:
   ```
   sum(count_over_time({namespace="system", container="smtp-relay"} |= "not delivered, permanent error" [1h])) or vector(0)
   ```
3. Fila «Correo» en el dashboard Main: tamaño de la cola y, desde Loki, entregados, intentos aplazados (`will retry` cuenta intentos, no correos) y descartados.
4. **Checkpoint:** los paneles muestran los correos de la fase 4. Para probar las alertas, bajar un momento el umbral a `-1` y el `for` a 0, confirmar que el aviso llega a IRM y restaurar ambos.

## Fase 6 · Cierre (unas horas después)
1. Buscar en Loki `permission denied`, `EACCES`, `EROFS` y `not permitted` desde el despliegue.
2. Corregir en la tarea lo que ha cambiado (`require_tls` está obsoleto e ignorado: es `starttls yes`; y `tls off` en vez de STARTTLS interno), marcar los criterios y pedirte el OK para cerrarla. Con él, esos cambios de la tarea van en una PR final solo de documentación, también desde una rama nueva.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
- **Despliegue**: PR #635. Probado antes en local contra un SMTP falso: entrega con TLS, cola conservada al reiniciar, reintento tras un `421` y sin envío si el servidor no ofrece STARTTLS.
- **Un rechazo definitivo no se reintenta**: maddy descarta el correo al primer intento, también con un `535` (clave no válida). Por eso hay una segunda alerta, «Mail Discarded», además de «Mail Queue Stuck». Las dos se probaron hasta Grafana IRM.
- **Panel**: se adaptó la pestaña «Emails» del dashboard Main, que leía los logs de Postfix, y se añadieron los intentos aplazados y los correos descartados.
- **`maddy_queue_length` no existe hasta el primer correo**: la alerta y el panel la completan con `up` para que valga 0 con el relay sano.
- **Carpeta de la cola**: `/data/smtp-relay/maddy`. Los restos de Postfix se borraron y el dueño de `/data/smtp-relay` está declarado en el repo `system`.
- **Criterio 4, parcial**: comprobado con correo real de Immich y Seerr. Authelia, Grafana y wger quedan sin probar.
- **Criterio 8, parcial**: sin errores de permisos al cerrar, poco después del despliegue; no se esperó unas horas.
- Se cierra así por decisión del usuario.
<!-- SECTION:NOTES:END -->
