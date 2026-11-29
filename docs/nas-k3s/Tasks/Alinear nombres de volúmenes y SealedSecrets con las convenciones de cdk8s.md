---
title: "Alinear nombres de volúmenes y SealedSecrets con las convenciones de cdk8s"
status: In Progress
priority: 2
labels:
  - kotlin-migration-review
  - naming
parent:
references: []
created_date: 2026-11-29 16:30
---

## Description

## 📌 TLDR

Renombrar en `main` (Tanka) 19 volúmenes hostPath y 23 SealedSecrets para que sigan las convenciones de nombres que el DSL de Kotlin (cdk8s) deriva solo. Así la migración no necesita nombres explícitos ni normalizaciones en el golden master.

## 🎯 Contexto funcional

En la rama `try-cdk8s` se migra de Tanka a cdk8s en Kotlin, validando con un golden master contra la rama `manifests`. El DSL deriva los nombres por convención. Cada recurso de `main` que no la sigue obliga a poner un nombre explícito en Kotlin o a añadir una normalización en `migration/src/main/kotlin/NormalizeManifests.kt`. Alinear `main` deja la migración más limpia.

El cambio no altera el comportamiento, pero al desplegarlo se reinician pods, y en los secretos se crea un `Secret` nuevo y se borra el viejo.

## ⚙️ Contexto técnico

**Convenciones:**
- **Volumen hostPath:** se llama como el último segmento de su `mountPath`, en minúsculas y con `.`/`_` → `-`.
- **SealedSecret:** `<app>-sealed-secret` para el principal y `<app>-<propósito>-sealed-secret` para los demás, donde `<app>` es la etiqueta `app`. Para la contraseña de Postgres en ámbito cluster-wide se usa `<app>-shared-sealed-secret`, como ya hacen 7 apps.

**Volúmenes (19):** jdownloader `downloads→output`, slskd `data→app`, mariadb `data→config`, postgres (CronJobs dump/prune/restore) `backup-storage→backups`, squaremap `web→html`, immich-machine-learning `model-cache→cache`, invidious-companion `cache→youtubei-js`, sftpgo `data→sftpgo`, node-exporter `root→host`, smartctl-exporter `run-udev→udev`, promtail `logs→log` y `machineid→machine-id`, loki `data→loki`, victoriametrics `data→victoria-metrics-data`, generic-device-plugin `device-plugin→device-plugins`, smtp-relay `spool→postfix`, traefik `acme→data`.

**SealedSecrets (23):**

| App | Actual → nuevo | Ámbito |
|---|---|---|
| authelia | `authelia-user-passwords` → `authelia-user-passwords-sealed-secret` | strict |
| authelia | `rsa-2048-key-sealed-secret` → `authelia-rsa-2048-key-sealed-secret` | strict |
| crowdsec | `crowdsec-bouncer-key` → `crowdsec-bouncer-key-sealed-secret` (también lo monta Traefik) | strict |
| crowdsec | `crowdsec-console` → `crowdsec-console-sealed-secret` | strict |
| crowdsec | `crowdsec-maxmind` → `crowdsec-maxmind-sealed-secret` | strict |
| crowdsec | `crowdsec-postgres-password` → `crowdsec-shared-sealed-secret` | wide |
| exporters | `immich-exporter-sealed-secret` → `exporters-immich-sealed-secret` | strict |
| exporters | `scraparr-sealed-secret` → `exporters-scraparr-sealed-secret` | strict |
| exporters | `nut-exporter-sealed-secret` → `exporters-nut-sealed-secret` | strict |
| exporters | `deluge-exporter-sealed-secret` → `exporters-deluge-sealed-secret` | strict |
| facturascripts | `facturascripts-db` → `facturascripts-shared-sealed-secret` | wide |
| mariadb-exporter | `my-cnf-sealed-secret` → `mariadb-exporter-my-cnf-sealed-secret` | strict |
| matrix | `synapse-secrets` → `matrix-synapse-sealed-secret` | strict |
| matrix | `synapse-db-sealed-secret` → `matrix-synapse-shared-sealed-secret` | wide |
| matrix | `registration-yaml-sealed-secret` → `matrix-registration-sealed-secret` | strict |
| matrix | `signing-key-sealed-secret` → `matrix-signing-key-sealed-secret` | strict |
| matrix | `whatsapp-appservice-sealed-secret` → `matrix-whatsapp-appservice-sealed-secret` | strict |
| matrix | `mautrix-whatsapp-sealed-secret` → `matrix-mautrix-whatsapp-sealed-secret` | strict |
| matrix | `mautrix-whatsapp-db-sealed-secret` → `matrix-mautrix-whatsapp-shared-sealed-secret` | wide |
| minecraft | `minecraft-rcon` → `minecraft-rcon-sealed-secret` | strict |
| minecraft | `minecraft-restic` → `minecraft-restic-sealed-secret` | strict |
| traefik | `traefik-cf-dns-api-token` → `traefik-cf-dns-api-token-sealed-secret` | strict |
| victoriametrics | `vm-license-sealed-secret` → `victoriametrics-license-sealed-secret` | strict |

**Decisiones:**
- **exporters/matrix:** se prefija con la etiqueta `app`. Separar la etiqueta por componente sería más limpio, pero exige borrar y recrear Applications de ArgoCD, y las 44 tienen `resources-finalizer`, así que borrarlas arrastraría sus recursos.
- **Excepciones (en Kotlin llevan nombre explícito):**
  - `argocd-secret` y `argocd-oidc-secret`: ArgoCD exige esos nombres.
  - Volúmenes `varlog` y `varlibdockercontainers` de `crowdsec-agent`: vienen fijos en las plantillas del chart vendorizado.

**Volver a sellar los strict sin exponer valores:** en ámbito strict, el nombre y el namespace forman parte del cifrado. Se lee el `Secret` vivo con `kubectl` y cada clave pasa por tubería directamente a `kubeseal --raw` con el nombre nuevo, y de ahí al `.secrets.json`. Ningún valor se imprime. Para verificar, antes del cambio se guarda un sha256 del `.data` de cada secreto viejo y después se compara con el del nuevo.

## Acceptance Criteria

- [ ] #1 Los 19 volúmenes hostPath se llaman como el último segmento de su `mountPath`, y los pods afectados vuelven a `Running` con sus datos intactos
- [ ] #2 Los 23 SealedSecrets siguen `<app>[-<propósito>]-sealed-secret`, con todas sus referencias actualizadas, y los strict vueltos a sellar
- [ ] #3 Cada `Secret` nuevo tiene el mismo contenido que el viejo, comprobado por hash
- [ ] #4 Sin restos: no queda ningún `Secret` ni `SealedSecret` con nombre viejo en el clúster, ni referencias en el código
- [ ] #5 Después de cada PR, todas las Applications de ArgoCD siguen `Synced`/`Healthy`, todos los pods `Running` y no hay errores nuevos en Loki
- [ ] #6 Excepciones documentadas para la rama de cdk8s: los 2 secretos de ArgoCD y los 2 volúmenes del chart de crowdsec

## Implementation Plan

Cuatro PRs, de menos a más riesgo, verificando con kubectl, ArgoCD y Loki entre cada una:

1. **Volúmenes (19).** Renombrar `volumes[].name` y `volumeMounts[].name` a la vez. Comprobar con `tk eval` que el único diff son los nombres.
2. **Secretos wide (4):** crowdsec-postgres, facturascripts, matrix synapse-db y mautrix-db. No hace falta volver a sellarlos.
3. **Secretos strict poco críticos:** exporters (4), minecraft (2), victoriametrics y mariadb-exporter.
4. **Secretos strict críticos:** authelia (2), crowdsec (3, con Traefik), Traefik cf-dns y matrix (5).

En cada PR de secretos:
- Antes: guardar los hashes de los `Secret` viejos.
- Después: comparar con los nuevos, confirmar que el `SealedSecret` y el `Secret` viejos han desaparecido, que los pods están `Running` y que no hay errores en Loki.

## Implementation Notes
