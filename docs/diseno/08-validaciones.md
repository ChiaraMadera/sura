# 08 — Validaciones

Diseño de la validación de parcelas antes de generar la descripción (Fase 6 · HU-09 · RF-25, RF-26 · RN-09).

## Qué valida

El paquete `dominio.validacion` implementa las reglas sobre una `Parcela` sin depender de Spring ni de archivos:

| Código | Regla | Tolerancia por defecto | Severidad | Cuándo corre |
|--------|-------|------------------------|-----------|--------------|
| V-01 | Suma de ángulos interiores igual a `(n − 2) × 180°` | 5” | `ERROR` | Análisis y validación completa |
| V-02 | Superficie calculada igual a la escrita en el plano (si figura) | 1 m² | `ERROR` | Análisis y validación completa |
| V-03 | Medidas escritas en el plano (`A-B=1500.09`) iguales a las calculadas | 0.01 m | `ADVERTENCIA` | Análisis del plano |
| V-04 | Ángulos escritos dentro del polígono (`90°15'52"` o `70º42'`) iguales a los calculados | 2” | `ADVERTENCIA` | Análisis del plano |
| V-07 | Todos los lados tienen lindero cargado | — | `ADVERTENCIA` | Validación completa (y en vivo en la pantalla) |
| V-08 | El polígono no se cruza a sí mismo | — | `ERROR` | Análisis y validación completa |

La regla V-06 (nombres de vértice únicos) se garantiza al construir `Parcela`; en `AnalizarPlano`, los polígonos con vértices repetidos se descartan con aviso. V-05 corresponde a verificación de descripciones existentes (v2, HU-11).

## Clases principales

- `Severidad`: `ERROR` o `ADVERTENCIA`.
- `AlertaValidacion(codigo, severidad, mensaje)`: hallazgo inmutable listo para mostrar al usuario.
- `ToleranciasValidacion(cierreAngularSegundos, superficieMetrosCuadrados)`: tolerancias configurables (`POR_DEFECTO`: 5” y 1 m²).
- `ValidadorDeParcela`:
  - `validarGeometria(Parcela)`: corre V-01, V-02 y V-08 (usado por `AnalizarPlano`).
  - `validar(Parcela)`: corre V-01, V-02, V-08 y V-07.

## API e interfaz

- `POST /api/planos/analizar` devuelve `alertas: [{ codigo, severidad, mensaje }]` dentro de cada candidato.
- En la pantalla, los errores (`ERROR`) se muestran separados de las advertencias (`ADVERTENCIA`).
- Un error no impide generar la descripción ni descargar el Word, pero exige marcar la confirmación explícita antes de continuar (RN-09).

## Criterios de aceptación

- **CA-1:** ángulos que suman `359º57’10”` en un cuadrilátero reportan error `V-01` con suma, esperado y diferencia (`0º02’50”`).
- **CA-2:** diferencias de cierre angular de hasta 5” no generan error.
- **CA-3:** superficie declarada con diferencia mayor a 1 m² reporta error `V-02` mostrando ambas superficies y la diferencia.
- **CA-4:** un polígono con lados no adyacentes que se cruzan reporta error `V-08` indicando los lados involucrados.
- **CA-5:** lados sin lindero generan advertencia `V-07` en la validación completa, no en el análisis geométrico inicial.
