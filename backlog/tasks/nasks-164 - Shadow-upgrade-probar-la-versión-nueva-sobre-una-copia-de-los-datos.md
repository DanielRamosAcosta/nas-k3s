---
id: NASKS-164
title: Shadow upgrade - probar la versión nueva sobre una copia de los datos
status: To Do
assignee: []
created_date: 2026-12-14 00:05
labels:
  - reliability
  - backup
  - upgrades
  - postgres
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Antes de actualizar una app con estado delicado (FacturaScripts, Immich, Authelia…), levantar la versión nueva en el NAS contra una copia restaurada de su BBDD y validar que migra y funciona.

## 🎯 Contexto funcional

Surge de una conversación sobre cómo evitar que las actualizaciones rompan el auth o servicios core. Es una de las seis tareas que salieron de ahí: NASKS-163 (Renovate por tiers - servicios críticos sin automerge), NASKS-166 (Sondas sintéticas de blackbox sobre login y rutas críticas), NASKS-162 (Backup automático PreSync en apps con BBDD), NASKS-165 (Smoke test PostSync de login OIDC), NASKS-167 (Test de login en CI con clúster efímero (solo núcleo)) y NASKS-164 (Shadow upgrade - probar la versión nueva sobre una copia de los datos).

En apps como FacturaScripts lo que rompe no es arrancar, sino las migraciones sobre los datos reales, y ningún entorno vacío lo reproduce. Un shadow upgrade lo prueba con los datos de verdad y sin tocar producción: si va bien se actualiza la real, y si no se borra la copia sin consecuencias.

## ⚙️ Contexto técnico

- Restaurar el último dump lógico de la app en una BBDD temporal (`<db>_shadow`) en el Postgres/MariaDB compartido; ver skill `postgres-restore-backup`.
- Levantar la imagen nueva con otro nombre o en un namespace temporal, apuntando a la BBDD shadow, sin Ingress público (port-forward) y sin efectos externos (SMTP, webhooks, cron jobs).
- Ejecutar las migraciones (en FacturaScripts hay que forzarlas a mano: `Plugins::deploy`, `Migrations::run`, `DbUpdater`) y una comprobación funcional mínima.
- Limpiar: borrar workload y BBDD shadow.
- Empaquetarlo como skill o script reutilizable (`/shadow-upgrade <app> <imagen>`) y aplicarlo solo a las apps que lo merecen.
- Ojo con el disco y con los ficheros fuera de la BBDD (uploads, media): si la versión los migra, la copia shadow tiene que montar una copia o un snapshot, nunca el directorio real.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Existe un procedimiento reutilizable (skill o script) que levanta la versión nueva de una app contra una copia restaurada de su BBDD
- [ ] #2 La instancia shadow no tiene Ingress público ni efectos externos (correo, webhooks, crons) y no escribe en los datos reales
- [ ] #3 Al terminar se borran la instancia y la BBDD shadow
- [ ] #4 Se ha probado al menos con FacturaScripts
<!-- AC:END -->
