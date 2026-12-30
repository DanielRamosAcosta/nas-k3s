---
id: NASKS-149.2
title: Pasar a restic los backups de Postgres y MariaDB
status: In Progress
assignee: []
created_date: '2026-12-30T18:22:32Z'
updated_date: '2026-12-30T18:36:35Z'
field_updated_at:
  status: '2026-12-30T18:22:32.448Z'
  content: '2026-12-30T18:36:35.996Z'
labels:
  - backup
  - databases
  - reliability
dependencies: []
references:
  - src/main/kotlin/namespaces/databases/Backups.kt
parent_task_id: NASKS-149
priority: high
ordinal: 90000
workflow_history:
  - at: '2026-12-30T18:22:32Z'
    status: To Do
  - at: '2026-12-30T18:22:32Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
## 📌 TLDR

Guardar los volcados de Postgres y MariaDB en repositorios restic, con la misma contraseña que Minecraft, y pasar a ellos los volcados antiguos.

## 🎯 Contexto funcional

Cada servicio rotaba sus copias a su manera: Minecraft con restic y las bases de datos con un script propio. Con restic hay un solo mecanismo y una sola contraseña que custodiar, las copias van cifradas, ocupan menos y quedan listas para llevarlas fuera del NAS.

La contraseña pasa a ser imprescindible: sin ella no se puede restaurar nada. Tiene que estar en el gestor de contraseñas, porque la clave que descifra los Sealed Secrets vive en el propio NAS.

## ⚙️ Contexto técnico

- Un repositorio por servidor: `/cold-data/<app>/restic`. Un CronJob `<app>-backup` a la 01:00: volcado con la imagen del servidor, guardado con la de restic, y retención y `restic check` al final. Sustituye a `logical-dump` y `logical-prune`.
- Los volcados van sin comprimir a restic, que comprime y deduplica. Pasan por un `emptyDir`.
- `<app>-restore` mantiene el mismo uso (`restore-<db>-<latest|YYYYMMDD>`). El volcado de seguridad previo se guarda también en restic.
- Volcados antiguos: 240 de Postgres (15 GB) y 8 de MariaDB. Se pasan con un script de un solo uso, que conserva la fecha original y compara el contenido; no se guarda en el repo.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Cada noche se guarda en restic cada BBDD de Postgres y MariaDB, con retención de 7 diarias, 4 semanales y 6 mensuales
- [ ] #2 Una BBDD que falla no impide guardar las demás y deja el job en error
- [ ] #3 Todos los volcados antiguos están en restic, con su fecha original y el contenido comprobado
- [ ] #4 Restauración probada en real desde una copia nueva y desde una migrada
- [ ] #5 Los volcados antiguos solo se borran con el OK del usuario, cuando todo lo anterior esté comprobado
- [ ] #6 Las guías de backup y restauración describen el flujo con restic
- [ ] #7 Una alerta de Grafana avisa si cualquier CronJob *-backup lleva más de 26 horas sin terminar bien, o no ha terminado bien nunca
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementado en local el 30-12-2026, sin desplegar. Ensayado en pods temporales con servidores de usar y tirar:

- **Postgres:** copia, restauración con `latest` y por día, volcado de seguridad, y abortos por conexión abierta, día inexistente y BBDD que falla.
- **MariaDB:** migrados los 8 volcados reales a un repositorio temporal con fecha y contenido correctos; relanzar la migración no duplica nada. Un volcado migrado (25-12) se restaura con 73 tablas y 94 libros.

Se retira el marcador `backup_log` (script, tabla y métrica `pg_backup_last_backup_epoch`): ninguna alerta lo usaba y solo cubría Postgres. Lo sustituye una alerta sobre `kube_cronjob_status_last_successful_time`. Pendiente al desplegar: crear la alerta y borrar la tabla `backup_log` de la BBDD `monitoring`.
<!-- SECTION:NOTES:END -->
