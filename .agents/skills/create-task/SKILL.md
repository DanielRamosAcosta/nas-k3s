---
name: create-task
description: Explica cómo crear tareas en Backlog.md con el CLI `backlog`. Usar cuando se ordene crear una tarea nueva.
---

# create-task — crear una tarea en Backlog.md

## 1. Acordar los criterios de aceptación

Comprueba primero que no exista ya: `backlog search "<tema>" --type task`.

Decide qué criterios de aceptación debe tener la tarea en base a la conversación mantenida. Transmíteselos al usuario y pídele que los confirme. Si has hecho análisis con el usuario, deja todo documentado al crear la tarea.

## 2. Crear la tarea

Escribe la descripción en un fichero temporal y créala con el CLI:

```bash
backlog task create '<título>' \
  -d "$(cat <fichero-descripción>)" \
  --priority medium \
  -l etiqueta1,etiqueta2 \
  --ac '<criterio 1>' \
  --ac '<criterio 2>' \
  --ref '<url o ruta>'
```

- **Título**: descriptivo, 1–200 caracteres.
- **Descripción**, con estos encabezados:
  - `## 📌 TLDR` — resumen breve, 1–3 frases.
  - `## 🎯 Contexto funcional` — qué hace la tarea y por qué es necesaria.
  - `## ⚙️ Contexto técnico` — cómo se implementará, qué servicios/APIs/librerías, qué endpoints o métricas se tocan.
- **Prioridad**: `high`, `medium` o `low`, según lo hablado.
- **Criterios de aceptación**: los confirmados, en alto nivel. Un `--ac` por criterio, de una sola línea.
- **Referencias** (`--ref`): investigación, documentación o pruebas ya realizadas.
- **Relaciones**, si aplica: `-p NASKS-N` (tarea padre) y `--dep NASKS-N` (dependencias).
- Usa comillas simples si el texto lleva comillas invertidas: entre comillas dobles, el shell las ejecuta.

Si la tarea es para **crear un servicio nuevo**, añade `--dod 'desplegar con /deploy'`. No lo pongas como criterio de aceptación.

## Qué NO hacer al crear

- No incluyas un plan de implementación ni notas (`--plan`, `--notes`): el plan se añade al empezar a ejecutar y las notas al terminar.
- No busques el siguiente ID: lo asigna Backlog.
