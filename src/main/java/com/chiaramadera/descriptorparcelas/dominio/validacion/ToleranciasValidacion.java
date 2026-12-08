package com.chiaramadera.descriptorparcelas.dominio.validacion;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Tolerancias de las reglas de validación (RN-09).
 *
 * @param cierreAngularSegundos     diferencia máxima tolerada en la suma de ángulos interiores, en segundos
 * @param superficieMetrosCuadrados diferencia máxima tolerada entre superficie calculada y declarada, en m²
 */
public record ToleranciasValidacion(int cierreAngularSegundos, BigDecimal superficieMetrosCuadrados) {

    /** Tolerancias iniciales acordadas en RN-09: 5” para cierre angular y 1 m² para superficie. */
    public static final ToleranciasValidacion POR_DEFECTO = new ToleranciasValidacion(5, BigDecimal.ONE);

    public ToleranciasValidacion {
        if (cierreAngularSegundos < 0) {
            throw new IllegalArgumentException("La tolerancia de cierre angular no puede ser negativa");
        }
        Objects.requireNonNull(superficieMetrosCuadrados, "Falta la tolerancia de superficie");
        if (superficieMetrosCuadrados.signum() < 0) {
            throw new IllegalArgumentException("La tolerancia de superficie no puede ser negativa");
        }
    }
}
