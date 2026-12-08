package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.validacion.AlertaValidacion;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Una parcela encontrada en el plano, con sus datos calculados.
 *
 * @param parcela vértices, lados (medida y rumbo), ángulos y superficies; los linderos vienen vacíos
 * @param designacion la designación escrita dentro del polígono ("9999-0001"), si hay
 * @param avisos lo que conviene revisar de esta parcela (por ejemplo, huecos cerrados entre líneas)
 * @param alertas hallazgos de validación geométrica y de superficie (RN-09)
 */
public record ParcelaDetectada(
        Parcela parcela, @Nullable String designacion, List<String> avisos, List<AlertaValidacion> alertas) {

    public ParcelaDetectada {
        Objects.requireNonNull(parcela, "Falta la parcela");
        avisos = List.copyOf(avisos);
        alertas = List.copyOf(alertas);
    }

    public ParcelaDetectada(Parcela parcela, @Nullable String designacion, List<String> avisos) {
        this(parcela, designacion, avisos, List.of());
    }
}
