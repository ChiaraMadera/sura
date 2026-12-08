package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;

/** La descripción redactada de un lote dentro de un plano con varios lotes (HU-10). */
public record DescripcionLoteDto(String titulo, String texto) {

    public static DescripcionLoteDto de(DescripcionLote lote) {
        return new DescripcionLoteDto(lote.titulo(), lote.texto());
    }
}
