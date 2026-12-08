package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.TipoJurisdiccion;
import com.chiaramadera.descriptorparcelas.dominio.modelo.TipoLote;
import jakarta.validation.constraints.NotBlank;
import org.jspecify.annotations.Nullable;

/** Los datos del inmueble que carga la secretaria (HU-05). Si no viene {@code tipoLote}, se asume rural. */
public record EncabezadoDto(
        @Nullable TipoLote tipoLote,
        @NotBlank(message = "falta el departamento") String departamento,
        @NotBlank(message = "falta la pedanía") String pedania,
        @Nullable String lugar,
        @Nullable TipoJurisdiccion tipoJurisdiccion,
        @Nullable String jurisdiccion,
        @Nullable String calle,
        @Nullable String manzanaOficial,
        @NotBlank(message = "falta la designación") String designacion) {

    public EncabezadoDto(String departamento, String pedania, @Nullable String lugar, String designacion) {
        this(TipoLote.RURAL, departamento, pedania, lugar, null, null, null, null, designacion);
    }

    public DatosEncabezado aDatos() {
        TipoLote tipo = tipoLote == null ? TipoLote.RURAL : tipoLote;
        return new DatosEncabezado(
                tipo, departamento, pedania, lugar, tipoJurisdiccion, jurisdiccion, calle, manzanaOficial, designacion);
    }
}
