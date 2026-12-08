package com.chiaramadera.descriptorparcelas.dominio.modelo;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Datos del inmueble que van al principio de la descripción.
 *
 * @param tipoLote         si es rural o urbano
 * @param lugar            solo para lotes rurales; opcional (si es nulo o vacío, se omite)
 * @param tipoJurisdiccion solo para lotes urbanos; si es municipalidad o comuna (se omite si no hay jurisdicción)
 * @param jurisdiccion     solo para lotes urbanos; opcional (nombre de la municipalidad o comuna)
 * @param calle            solo para lotes urbanos; obligatorio en ese caso (por ejemplo, "DORREGO s/n")
 * @param manzanaOficial   solo para lotes urbanos; opcional (por ejemplo, "106")
 * @param designacion      por ejemplo, "LOTE 1234-5678" o "LOTE 102"
 */
public record DatosEncabezado(
        TipoLote tipoLote,
        String departamento,
        String pedania,
        @Nullable String lugar,
        @Nullable TipoJurisdiccion tipoJurisdiccion,
        @Nullable String jurisdiccion,
        @Nullable String calle,
        @Nullable String manzanaOficial,
        String designacion) {

    public DatosEncabezado {
        tipoLote = Objects.requireNonNull(tipoLote, "Falta indicar el tipo de lote");
        departamento = requerido(departamento, "departamento");
        pedania = requerido(pedania, "pedanía");
        designacion = requerido(designacion, "designación");
        if (tipoLote == TipoLote.URBANO) {
            lugar = null;
            jurisdiccion = opcional(jurisdiccion);
            tipoJurisdiccion = jurisdiccion == null
                    ? null
                    : (tipoJurisdiccion == null ? TipoJurisdiccion.MUNICIPALIDAD : tipoJurisdiccion);
            calle = requerido(calle, "calle");
            manzanaOficial = opcional(manzanaOficial);
        } else {
            lugar = opcional(lugar);
            tipoJurisdiccion = null;
            jurisdiccion = null;
            calle = null;
            manzanaOficial = null;
        }
    }

    /** Atajo para lotes rurales. */
    public DatosEncabezado(String departamento, String pedania, @Nullable String lugar, String designacion) {
        this(TipoLote.RURAL, departamento, pedania, lugar, null, null, null, null, designacion);
    }

    /** Crea el encabezado de un lote rural. */
    public static DatosEncabezado rural(
            String departamento, String pedania, @Nullable String lugar, String designacion) {
        return new DatosEncabezado(TipoLote.RURAL, departamento, pedania, lugar, null, null, null, null, designacion);
    }

    /** Crea el encabezado de un lote urbano eligiendo municipalidad o comuna (ambas opcionales, igual que la manzana). */
    public static DatosEncabezado urbano(
            String departamento,
            String pedania,
            @Nullable TipoJurisdiccion tipoJurisdiccion,
            @Nullable String jurisdiccion,
            String calle,
            @Nullable String manzanaOficial,
            String designacion) {
        return new DatosEncabezado(
                TipoLote.URBANO,
                departamento,
                pedania,
                null,
                tipoJurisdiccion,
                jurisdiccion,
                calle,
                manzanaOficial,
                designacion);
    }

    /** Crea el encabezado de un lote urbano con municipalidad (opcional, igual que la manzana oficial). */
    public static DatosEncabezado urbano(
            String departamento,
            String pedania,
            @Nullable String municipalidad,
            String calle,
            @Nullable String manzanaOficial,
            String designacion) {
        return urbano(
                departamento,
                pedania,
                TipoJurisdiccion.MUNICIPALIDAD,
                municipalidad,
                calle,
                manzanaOficial,
                designacion);
    }

    public boolean esUrbano() {
        return tipoLote == TipoLote.URBANO;
    }

    public boolean tieneLugar() {
        return lugar != null;
    }

    private static @Nullable String opcional(@Nullable String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }

    private static String requerido(@Nullable String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta completar: " + campo);
        }
        return valor.strip();
    }
}
