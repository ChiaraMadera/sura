package com.chiaramadera.descriptorparcelas.dominio.validacion;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Tolerancias de las reglas de validación (RN-09).
 *
 * @param cierreAngularSegundos     diferencia máxima tolerada en la suma de ángulos interiores, en segundos (V-01)
 * @param superficieMetrosCuadrados diferencia máxima tolerada entre superficie calculada y declarada, en m² (V-02)
 * @param medidaEscritaMetros       diferencia máxima tolerada entre medida escrita en el plano y calculada, en m (V-03)
 * @param anguloEscritoSegundos     diferencia máxima tolerada entre ángulo escrito en el plano y calculado, en segundos
 *     (V-04)
 */
public record ToleranciasValidacion(
        int cierreAngularSegundos,
        BigDecimal superficieMetrosCuadrados,
        BigDecimal medidaEscritaMetros,
        int anguloEscritoSegundos) {

    private static final BigDecimal TOLERANCIA_MEDIDA_POR_DEFECTO = new BigDecimal("0.01");
    private static final int TOLERANCIA_ANGULO_POR_DEFECTO = 2;

    /** Tolerancias iniciales acordadas en RN-09: 5”, 1 m², 0.01 m y 2”. */
    public static final ToleranciasValidacion POR_DEFECTO =
            new ToleranciasValidacion(5, BigDecimal.ONE, TOLERANCIA_MEDIDA_POR_DEFECTO, TOLERANCIA_ANGULO_POR_DEFECTO);

    public ToleranciasValidacion {
        if (cierreAngularSegundos < 0) {
            throw new IllegalArgumentException("La tolerancia de cierre angular no puede ser negativa");
        }
        Objects.requireNonNull(superficieMetrosCuadrados, "Falta la tolerancia de superficie");
        if (superficieMetrosCuadrados.signum() < 0) {
            throw new IllegalArgumentException("La tolerancia de superficie no puede ser negativa");
        }
        Objects.requireNonNull(medidaEscritaMetros, "Falta la tolerancia de medida escrita");
        if (medidaEscritaMetros.signum() < 0) {
            throw new IllegalArgumentException("La tolerancia de medida escrita no puede ser negativa");
        }
        if (anguloEscritoSegundos < 0) {
            throw new IllegalArgumentException("La tolerancia de ángulo escrito no puede ser negativa");
        }
    }

    /** Atajo con las tolerancias por defecto para cotas escritas en el plano (0.01 m y 2”). */
    public ToleranciasValidacion(int cierreAngularSegundos, BigDecimal superficieMetrosCuadrados) {
        this(
                cierreAngularSegundos,
                superficieMetrosCuadrados,
                TOLERANCIA_MEDIDA_POR_DEFECTO,
                TOLERANCIA_ANGULO_POR_DEFECTO);
    }
}
