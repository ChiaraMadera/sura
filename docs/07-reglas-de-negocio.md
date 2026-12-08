# 07 — Reglas de negocio

Reglas que el sistema debe respetar. Salen de las entrevistas con la oficina y del análisis de planos y descripciones de ejemplo.

## RN-01 — Recorrido del polígono

- La descripción recorre el polígono desde un vértice inicial hasta volver a él.
- El vértice inicial lo elige el usuario; por defecto, el primero que propone el sistema. En los ejemplos se empieza por A, E, F, F2 o 1: **no se asume** que se empieza por A.
- El sentido del recorrido se detecta con el signo del área (fórmula de Gauss).

## RN-02 — Nombres de vértices

- Pueden ser letras (`A`), números (`12`) o combinados (`F2`, `B1`), y se pueden mezclar en un mismo polígono (`F, 1, 2, 4, …, 39, D, E`).
- La numeración puede tener saltos (de 2 se pasa a 4). No es un error.
- Con pocos vértices la oficina suele usar letras; con muchos, números.

## RN-03 — Medida

```
d = √((x₂ − x₁)² + (y₂ − y₁)²)
```

En metros, redondeada a 2 decimales (`HALF_UP`) solo para mostrarla.

## RN-04 — Rumbo

El azimut de un lado se mide desde el norte, en sentido horario: `az = atan2(Δx, Δy)`, normalizado a [0°, 360°).

**Convención de la oficina** (deducida de 47 lados de ejemplo):

| Azimut | Rumbo |
|--------|-------|
| A menos de 3° de 0° | norte |
| A menos de 3° de 90° | este |
| A menos de 3° de 180° | sud |
| A menos de 3° de 270° | oeste |
| Resto entre 0° y 90° | noreste |
| Resto entre 90° y 180° | sudeste |
| Resto entre 180° y 270° | sudoeste |
| Resto entre 270° y 360° | noroeste |

Ejemplos reales: 358.6° → norte · 352.0° → noroeste · 88.1° → este · 11.4° → noreste · 191.3° → sudoeste.

La tolerancia de 3° es configurable. Se escribe "sud" (no "sur"), como en los textos de la oficina.

## RN-05 — Ángulo interior

En el vértice V, con P el anterior y N el siguiente:

```
α = (az(V→P) − az(V→N)) mod 360°      si el recorrido es horario
α = 360° − (az(V→P) − az(V→N)) mod 360°   si es antihorario
```

Se redondea al segundo y se escribe `90º07’22”` (minutos y segundos con 2 dígitos), o bien al minuto más cercano (`90º07’`) si el usuario elige grados y minutos. Puede ser mayor a 180° en polígonos cóncavos (por ejemplo `269º58’02”`).

## RN-06 — Superficie

```
S = ½ · |Σ (xᵢ · yᵢ₊₁ − xᵢ₊₁ · yᵢ)|
```

Se expresa como hectáreas enteras más el resto en m² con 2 decimales: 425475.55 m² → `42Has 5475.55m2`. Si la superficie es menor a 1 hectárea, se omiten las hectáreas: 604.55 m² → `604.55m2`.

Al leer superficies escritas se aceptan variantes: `Has` o `Ha`, `m2` o `m²`, coma o punto decimal y punto de miles (`14Ha 4.564.48m²`).

## RN-07 — Plantilla de redacción

Un solo párrafo. Entre corchetes, lo que se omite si no aplica.

**Lote rural:**

```
Inmueble ubicado en el Departamento {DEPARTAMENTO}, Pedanía {PEDANIA}[, Lugar denominado {LUGAR}],
que se designa como {DESIGNACION}, se describe como parcela de {n} lados que ...
```

**Lote urbano:**

```
Inmueble ubicado en el Departamento {DEPARTAMENTO}, Pedanía {PEDANIA}[, Municipalidad de {JURISDICCION} | , Comuna de {JURISDICCION}],
calle {CALLE}, designado como {DESIGNACION}[ de la MANZANA OFICIAL {MANZANA_OFICIAL}]
que se describe como sigue: PARCELA de {n} lados que ...
```

**Recorrido y cierre (común a ambos):**

```
partiendo del vértice {V1} con rumbo {rumbo} hasta el vértice {V2} mide {medida}m (Lado {V1}-{V2})[ colindando con {lindero}]
; desde el vértice {Vi} {RUMBO_ANGULO} {ángulo} hasta el vértice {Vi+1} mide {medida}m (Lado {Vi}-{Vi+1})[ colindando con {lindero}]
; desde el vértice {Vn} {RUMBO_ANGULO} {ángulo} hasta el vértice inicial {V1}, cerrando la figura con un ángulo de {ángulo V1},
  mide {medida}m (Lado {Vn}-{V1})[ colindando con {lindero}]
. Formando una SUPERFICIE de {superficie}.
```

- `{RUMBO_ANGULO}` = `con rumbo {rumbo} y ángulo de`, o `con ángulo de` si el rumbo va solo en el primer lado.
- El primer lado no lleva ángulo: el del vértice inicial va al final ("cerrando la figura").
- Departamento, pedanía, lugar (rural) y municipalidad (urbano) en mayúsculas, como los carga el usuario.

## RN-08 — Linderos

- Texto libre: "Camino público", "Parcela 264-7615", "en parte con Parcela 101 y en parte con Parcela 102 de la Mz 5".
- Si 2 o más lados consecutivos tienen el mismo lindero, se escribe una vez, en el último: "colindando estos tres lados con Camino público" (en letras hasta diez; desde 11, en número).
- En subdivisiones, el lado compartido con otro lote del mismo plano es "Lote {designación} del mismo plano".

## RN-09 — Validaciones (v1)

| ID | Regla | Tolerancia inicial | Severidad |
|----|-------|--------------------|-----------|
| V-01 | Suma de ángulos interiores = (n − 2) × 180° | 5” (redondeo) | Error |
| V-02 | Superficie declarada = superficie calculada | 1 m² | Error |
| V-03 | Medidas escritas en el plano = calculadas | 0.01 m | Advertencia |
| V-04 | Ángulos escritos en el plano = calculados | 2” | Advertencia |
| V-05 | Rumbo de la descripción = rumbo de la geometría | — | Advertencia |
| V-06 | Nombres de vértice únicos | — | Error |
| V-07 | Todos los lados tienen lindero | — | Advertencia |
| V-08 | El polígono no se cruza a sí mismo | — | Error |

Un error no impide generar la descripción, pero exige confirmación. Las tolerancias son configurables y se ajustarán con la oficina.

Referencia de ejemplos: diferencias de 1” a 3” aparecieron en descripciones correctas (redondeo); una diferencia de 2’50” fue un error real.
