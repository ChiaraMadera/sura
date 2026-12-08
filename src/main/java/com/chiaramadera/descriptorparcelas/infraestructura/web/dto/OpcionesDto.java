package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.dominio.descripcion.FormatoAngulo;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import org.jspecify.annotations.Nullable;

/** Variantes de redacción; lo que se omite toma el valor por defecto. */
public record OpcionesDto(
        @Nullable Boolean rumboEnTodosLosLados,
        @Nullable Boolean agruparLinderos,
        @Nullable FormatoAngulo formatoAngulo) {

    public OpcionesDto(@Nullable Boolean rumboEnTodosLosLados, @Nullable Boolean agruparLinderos) {
        this(rumboEnTodosLosLados, agruparLinderos, null);
    }

    public static OpcionesDescripcion aOpciones(@Nullable OpcionesDto opciones) {
        OpcionesDescripcion porDefecto = OpcionesDescripcion.POR_DEFECTO;
        if (opciones == null) {
            return porDefecto;
        }
        return new OpcionesDescripcion(
                valorO(opciones.rumboEnTodosLosLados(), porDefecto.rumboEnTodosLosLados()),
                valorO(opciones.agruparLinderos(), porDefecto.agruparLinderos()),
                opciones.formatoAngulo() == null ? porDefecto.formatoAngulo() : opciones.formatoAngulo());
    }

    private static boolean valorO(@Nullable Boolean valor, boolean porDefecto) {
        return valor == null ? porDefecto : valor;
    }
}
