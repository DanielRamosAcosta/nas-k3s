---
id: doc-6
title: Postgres — crear un backup ad-hoc
created_date: '2026-07-16T20:57:00Z'
updated_date: '2026-12-30T18:30:42Z'
labels:
  - postgres
  - backup
  - runbook
---
Forzar un backup lógico inmediato de **todas** las BBDD del clúster Postgres, p. ej. como red de seguridad justo antes de subir una versión mayor de un servicio (immich, synapse, etc.).

No hace falta código nuevo: se dispara a mano el CronJob del backup nocturno (`postgres-backup`), que descubre las BBDD dinámicamente, hace un `pg_dump --clean --if-exists` de cada una y lo guarda como un snapshot en el repositorio restic `/cold-data/postgres/restic`.

## Cuándo usarlo

- Antes de un upgrade de riesgo de un servicio (migración de esquema que podría corromper su BBDD).
- Antes de cualquier operación manual sobre una BBDD.

Para restaurar, ver la guía **«Postgres — restaurar desde un backup»**.

## Pasos

1. Disparar un dump inmediato de todas las BBDD:

   ```bash
   kubectl -n databases create job manual-backup-$(date +%s) --from=cronjob/postgres-backup
   ```

2. Seguir el progreso (recorre todas las BBDD, una línea `listo (<tamaño>)` por cada una):

   ```bash
   kubectl -n databases logs -f job/manual-backup-<ts> -c dump   # los volcados
   kubectl -n databases logs -f job/manual-backup-<ts> -c backup   # restic
   ```

   > Los logs también están en Loki: `{namespace="databases", pod=~"manual-backup-.*"}`.

3. Comprobar que el Job ha terminado bien: si alguna BBDD falla, se guardan las demás y el Job acaba en error.

## Notas

- El dump es de **todas** las BBDD, no solo la del servicio que vas a tocar — es lo esperado y barato.
- La retención (7 diarias, 4 semanales y 6 mensuales) se aplica al final de cada backup y conserva el último snapshot **de cada día**, así que el ad-hoc sobrevive hasta que haya otro posterior el mismo día.
- Al terminar, el Job queda en el historial (`successfulJobsHistoryLimit`); no hace falta borrarlo a mano.
