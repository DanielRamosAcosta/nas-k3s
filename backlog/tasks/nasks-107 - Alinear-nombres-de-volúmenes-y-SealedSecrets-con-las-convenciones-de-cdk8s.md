---
id: NASKS-107
title: Alinear nombres de volúmenes y SealedSecrets con las convenciones de cdk8s
status: Done
assignee: []
created_date: 2026-11-29 16:30
labels:
  - kotlin-migration-review
  - naming
dependencies: []
priority: medium
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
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
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Los 19 volúmenes hostPath se llaman como el último segmento de su `mountPath`, y los pods afectados vuelven a `Running` con sus datos intactos
- [x] #2 Los 23 SealedSecrets siguen `<app>[-<propósito>]-sealed-secret`, con todas sus referencias actualizadas, y los strict vueltos a sellar
- [x] #3 Cada `Secret` nuevo tiene el mismo contenido que el viejo, comprobado por hash
- [x] #4 Sin restos: no queda ningún `Secret` ni `SealedSecret` con nombre viejo en el clúster, ni referencias en el código
- [x] #5 Después de cada PR, todas las Applications de ArgoCD siguen `Synced`/`Healthy`, todos los pods `Running` y no hay errores nuevos en Loki
- [x] #6 Excepciones documentadas para la rama de cdk8s: los 2 secretos de ArgoCD y los 2 volúmenes del chart de crowdsec
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Cuatro PRs, de menos a más riesgo, verificando con kubectl, ArgoCD y Loki entre cada una:

1. **Volúmenes (19).** Renombrar `volumes[].name` y `volumeMounts[].name` a la vez. Comprobar con `tk eval` que el único diff son los nombres.
2. **Secretos wide (4):** crowdsec-postgres, facturascripts, matrix synapse-db y mautrix-db. No hace falta volver a sellarlos.
3. **Secretos strict poco críticos:** exporters (4), minecraft (2), victoriametrics y mariadb-exporter.
4. **Secretos strict críticos:** authelia (2), crowdsec (3, con Traefik), Traefik cf-dns y matrix (5).

En cada PR de secretos:
- Antes: guardar los hashes de los `Secret` viejos.
- Después: comparar con los nuevos, confirmar que el `SealedSecret` y el `Secret` viejos han desaparecido, que los pods están `Running` y que no hay errores en Loki.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Desplegado en 5 PRs: #371 (volúmenes), #372 (wide), #373 (strict poco críticos), #374 (authelia/crowdsec/traefik) y #375 (matrix). Después de cada una se verificó con kubectl, ArgoCD y Loki.

- **Volúmenes (#371):**
  - Los 18 workloads quedaron con el nombre nuevo en el objeto vivo y completaron el rollout. Los CronJobs de postgres se actualizaron sin reinicio.
  - Datos intactos: `acme.json` de Traefik (TLS válido hasta 2027-01-30), `/config` de MariaDB, `/srv/sftpgo`, `/app` de slskd, 3 días de histórico en VictoriaMetrics y en Loki. La GPU (`squat.ai/dri`) sigue ofreciendo 10 slots.
  - Efecto del reinicio de Loki (~75 s, 15:21:40–15:22:56): promtail perdió un lote de logs hacia las 15:22:53, y `crowdsec-agent` cayó una vez (`loki is not ready`) y se recuperó solo.
- **Secretos (#372–#375):**
  - Los 23 `Secret` nuevos tienen exactamente el mismo `.data` que los viejos (sha256 comparado antes y después), y sus SealedSecrets están `Synced=True`.
  - Los 19 strict se resellaron clave a clave desde el `Secret` vivo (`kubectl get secret | jq | base64 -d | kubeseal --raw --scope strict`), sin imprimir valores.
  - Pruebas funcionales:
    - facturascripts responde 200 en `/login`.
    - Authelia sirve `openid-configuration` y su JWKS (`kid=main`, RS256).
    - Traefik responde 200 pasando por el bouncer.
    - Synapse responde en `/_matrix/client/versions`.
    - mautrix-whatsapp arranca con `Bridge started` y `CONNECTED`.
    - Los exporters dan `up=1`.
- **Sin restos:**
  - No queda ningún `Secret`, `SealedSecret` ni ConfigMap con nombre viejo en el clúster.
  - No hay SealedSecrets vivos fuera de la rama `manifests` ni `Secret` huérfanos.
  - El código solo conserva referencias a los nombres nuevos.
  - Se corrigió la guía "Alta de usuario en el NAS", que sellaba con `authelia-user-passwords` (strict: un alta futura no habría descifrado).
- **Auditoría final del render:**
  - Volúmenes fuera de convención: solo `crowdsec-agent` (`varlog`, `varlibdockercontainers`, fijos en el chart).
  - SealedSecrets fuera de convención: solo `argocd-secret` y `argocd-oidc-secret`.
  - Total: 67 SealedSecrets.
- **Para la rama cdk8s:**
  - Quitar `canonicalizeVolumeNames` de `NormalizeManifests.kt`.
  - Las 4 excepciones de arriba llevan nombre explícito en Kotlin.
- **Hallazgo ajeno a la tarea:** el chart de crowdsec genera `crowdsec-lapi-secrets` con valores aleatorios en cada render. Así, cada push a `main` (incluso solo docs) cambia ese Secret en `manifests` y reinicia la LAPI y el agente de crowdsec.
<!-- SECTION:NOTES:END -->
