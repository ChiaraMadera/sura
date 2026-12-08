# 04 — Generador de descripción

**Historias:** HU-07 · **RF:** RF-19, RF-20, RF-21 · **Reglas:** RN-07, RN-08 · **Depende de:** 01, 02

## Objetivo

Convertir una `Parcela` en el texto de la descripción, con la misma redacción que usa la oficina.

## Diseño (implementado)

Paquete `dominio.descripcion`. La API lo va a usar para devolver el texto y para exportarlo a Word.

```java
public record OpcionesDescripcion(
    boolean rumboEnTodosLosLados,        // true por defecto; false = solo en el primero (variante vista en un ejemplo)
    boolean agruparLinderos              // true por defecto
) {
    public static final OpcionesDescripcion POR_DEFECTO;
}

public final class GeneradorDescripcion {
    public String generar(Parcela parcela);                              // con las opciones por defecto
    public String generar(Parcela parcela, OpcionesDescripcion opciones);
}
```

- El recorrido empieza en el primer vértice de la parcela; para empezar por otro, `Parcela.empezandoDesde` (RN-01).
- Si la parcela no tiene encabezado, lanza `IllegalArgumentException`: sin departamento, pedanía y designación el texto queda incompleto.
- La plantilla está en el código (`GeneradorDescripcion`), cubierta por tests con el texto exacto. Se pensó en un archivo `.properties` para cambiar la redacción sin recompilar, pero las variantes reales (rumbo en todos los lados o no, agrupar linderos) son opciones y no cambios de texto. Si la oficina pide otra redacción seguido, se mueve a un archivo.

## Plantilla

Un solo párrafo con 4 partes. Entre corchetes, lo que se omite si no aplica.

1. **Encabezado:** `Inmueble ubicado en el Departamento {DEPARTAMENTO}, Pedanía {PEDANIA}[, Lugar denominado {LUGAR}], que se designa como {DESIGNACION}, se describe como parcela de {n} lados que `
2. **Primer lado:** `partiendo del vértice {V1} con rumbo {rumbo} hasta el vértice {V2} mide {medida}m (Lado {V1}-{V2})[ colindando con {lindero}]`
3. **Lados intermedios:** `; desde el vértice {Vi} {RUMBO_ANGULO} {ángulo Vi} hasta el vértice {Vi+1} mide {medida}m (Lado {Vi}-{Vi+1})[ colindando con {lindero}]`
4. **Último lado:** `; desde el vértice {Vn} {RUMBO_ANGULO} {ángulo Vn} hasta el vértice inicial {V1}, cerrando la figura con un ángulo de {ángulo V1}, mide {medida}m (Lado {Vn}-{V1})[ colindando con {lindero}]`
5. **Cierre:** `. Formando una SUPERFICIE de {superficie}.`

`{RUMBO_ANGULO}` es `con rumbo {rumbo} y ángulo de` cuando se escribe el rumbo, o `con ángulo de` cuando no (así aparece en los textos de la oficina).

## Reglas

1. **Medidas:** punto decimal, 2 decimales, pegadas a `m`: `619.82m`.
2. **Ángulos:** `Angulo.toString()` → `90º07’22”`.
3. **Rumbo:** en minúscula (`Rumbo.texto()`).
4. **Encabezado:** departamento, pedanía y lugar en mayúsculas tal como los carga el usuario. Si `lugar` es null o vacío, se omite la frase completa.
5. **Agrupar linderos:** si 2 o más lados consecutivos tienen el mismo lindero, se escribe una sola vez en el último del grupo: `colindando estos {n en letras} lados con {lindero}` (dos, tres… diez; desde 11, el número). Si un lado tiene lindero null o vacío, no se escribe nada. Los linderos se comparan sin espacios de más. Un grupo no sigue del último lado al primero, porque el texto termina en el último.
6. **Superficie:** `FormatoSuperficie.formatear(superficieCalculada)`.
7. El texto no termina con espacios ni tiene dobles espacios.

## Criterios de aceptación

| # | Dado | Entonces |
|---|------|----------|
| 1 | Rectángulo de la diseño 02, encabezado `CORDOBA / TEST / null / LOTE 1-1`, linderos todos null | texto exacto: `Inmueble ubicado en el Departamento CORDOBA, Pedanía TEST, que se designa como LOTE 1-1, se describe como parcela de 4 lados que partiendo del vértice A con rumbo este hasta el vértice B mide 200.00m (Lado A-B); desde el vértice B con rumbo sud y ángulo de 90º00’00” hasta el vértice C mide 100.00m (Lado B-C); desde el vértice C con rumbo oeste y ángulo de 90º00’00” hasta el vértice D mide 200.00m (Lado C-D); desde el vértice D con rumbo norte y ángulo de 90º00’00” hasta el vértice inicial A, cerrando la figura con un ángulo de 90º00’00”, mide 100.00m (Lado D-A). Formando una SUPERFICIE de 2Has 0.00m2.` |
| 2 | `plano-6-lados` empezando por E, con los linderos E-H, H-G y G-F = "Camino público" | aparece una sola vez: `(Lado G-F) colindando estos tres lados con Camino público`; el texto completo coincide con el de la oficina salvo la plantilla (test `DescripcionDePlanoDeEjemploTest`) |
| 3 | Lugar = "PARAJE DE PRUEBA" | contiene `, Lugar denominado PARAJE DE PRUEBA,` |
| 4 | `rumboEnTodosLosLados = false` | solo el primer lado dice "con rumbo"; los demás, `desde el vértice X con ángulo de` |
| 5 | `agruparLinderos = false` | cada lado repite su lindero |
| 6 | Cualquier parcela | el texto empieza con "Inmueble ubicado" y termina con "m2." |

## Plantilla configurable (RF-24)

Todas las frases del texto salen de `PlantillaDescripcion` (`POR_DEFECTO` conserva exactamente RN-07 y RN-08). Se puede ajustar cualquier frase sin recompilar definiendo propiedades `descriptor.plantilla.*` en `application.properties` (o en un archivo `application.properties` junto al JAR en la PC de la oficina). Las claves no definidas mantienen el valor por defecto.

## Fuera de alcance

Linderos parciales ("en parte con X y en parte con Y"): se escriben como texto libre en el lindero. Leer una descripción existente (v2, verificación).
