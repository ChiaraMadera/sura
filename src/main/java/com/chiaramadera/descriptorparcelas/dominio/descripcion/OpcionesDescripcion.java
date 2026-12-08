package com.chiaramadera.descriptorparcelas.dominio.descripcion;

import java.util.Objects;

/**
 * Variantes de redacción que aparecen en los textos de la oficina.
 *
 * @param rumboEnTodosLosLados si cada lado dice su rumbo ("con rumbo sudoeste y ángulo de") o solo el primero ("con
 *     ángulo de")
 * @param agruparLinderos si los lados consecutivos con el mismo lindero se nombran juntos ("colindando estos tres lados
 *     con Camino público")
 * @param formatoAngulo si los ángulos se escriben con segundos o redondeados al minuto
 */
public record OpcionesDescripcion(boolean rumboEnTodosLosLados, boolean agruparLinderos, FormatoAngulo formatoAngulo) {

    public OpcionesDescripcion {
        formatoAngulo = Objects.requireNonNull(formatoAngulo, "Falta el formato de ángulo");
    }

    /** Con ángulos en grados, minutos y segundos. */
    public OpcionesDescripcion(boolean rumboEnTodosLosLados, boolean agruparLinderos) {
        this(rumboEnTodosLosLados, agruparLinderos, FormatoAngulo.GRADOS_MINUTOS_SEGUNDOS);
    }

    /** La redacción más común en los ejemplos: rumbo en todos los lados, linderos agrupados y ángulos en GMS. */
    public static final OpcionesDescripcion POR_DEFECTO =
            new OpcionesDescripcion(true, true, FormatoAngulo.GRADOS_MINUTOS_SEGUNDOS);
}
