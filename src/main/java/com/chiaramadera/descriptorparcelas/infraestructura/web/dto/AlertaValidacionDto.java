package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.dominio.validacion.AlertaValidacion;
import com.chiaramadera.descriptorparcelas.dominio.validacion.Severidad;

/** Una alerta de validación devuelta junto a la parcela detectada (HU-09). */
public record AlertaValidacionDto(String codigo, Severidad severidad, String mensaje) {

    public static AlertaValidacionDto de(AlertaValidacion alerta) {
        return new AlertaValidacionDto(alerta.codigo(), alerta.severidad(), alerta.mensaje());
    }
}
