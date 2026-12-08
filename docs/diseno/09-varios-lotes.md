# 09 — Varios lotes

Diseño del soporte para planos de subdivisión con varios lotes (Fase 7 · HU-10 · RF-29, RF-30, RF-31 · RN-08).

## Detección de linderos entre lotes vecinos (RF-30)

`DetectorDeLinderosVecinos` (en `dominio.deteccion`) recibe los lotes detectados en un mismo plano y completa automáticamente los linderos que no estén cargados cuando dos lotes comparten un lado:

- Dos lados se consideran vecinos si son colineales (distancia perpendicular ≤ `0.05 m`) y tienen un tramo superpuesto mayor a `0.05 m`. Dos lotes que solo se tocan en un vértice no se marcan como vecinos.
- Si el lado linda con un vecino: `"Lote {designación} del mismo plano"` (sin duplicar `"Lote "` si la designación ya empieza así; si no hay designación en el plano, usa el orden `"Lote N"`).
- Si un mismo lado linda con varios vecinos consecutivos, los ordena a lo largo del lado y escribe `"en parte con Lote X y en parte con Lote Y del mismo plano"`.
- Respeta siempre los linderos que ya estuvieran cargados y no modifica planos de un solo lote.

`AnalizarPlano` ejecuta este paso automáticamente cuando el plano tiene 2 o más parcelas válidas.

## Generación y exportación de varios lotes (RF-29, RF-31)

- `GenerarDescripcion.generarVarias(List<ParcelaEditada>, OpcionesDescripcion)` devuelve una `DescripcionLote(titulo, texto)` por cada lote.
- `POST /api/descripciones/lotes` expone la generación múltiple reutilizando `SolicitudExportacionDto`.
- `POST /api/descripciones/docx` ya exporta todos los lotes incluidos en un mismo documento Word, cada uno con su título en negrita y separado por una línea en blanco (`ExportarDescripcion` + `ExportadorDocx`).

## Interfaz web

- Cuando el plano tiene 2 o más lotes, cada tarjeta permite seleccionarlo para editar su designación, vértice inicial, linderos y confirmación de errores sin perder los cambios al pasar de un lote a otro.
- Cada lote tiene una casilla **Incluir** (marcada por defecto) para elegir qué lotes entran en la descripción y el Word.
- Al generar, se muestran todas las descripciones con su título; **Copiar texto** copia el conjunto completo y **Descargar Word** baja un único `.docx` con todos los lotes incluidos.

## Criterios de aceptación

- **CA-1:** un plano con varios lotes permite revisarlos todos y generar una descripción por cada lote incluido.
- **CA-2:** dos lotes vecinos que comparten un lado reciben automáticamente el lindero `"Lote X del mismo plano"`.
- **CA-3:** al descargar Word con varios lotes incluidos, todos salen en el mismo `.docx`, cada uno con su título.
