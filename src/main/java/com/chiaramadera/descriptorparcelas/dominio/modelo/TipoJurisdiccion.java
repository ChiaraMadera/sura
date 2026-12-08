package com.chiaramadera.descriptorparcelas.dominio.modelo;

/** Si el inmueble urbano pertenece a una municipalidad o a una comuna. */
public enum TipoJurisdiccion {
    MUNICIPALIDAD("Municipalidad"),
    COMUNA("Comuna");

    private final String texto;

    TipoJurisdiccion(String texto) {
        this.texto = texto;
    }

    /** Cómo se escribe en la descripción: {@code "Municipalidad"} o {@code "Comuna"}. */
    public String texto() {
        return texto;
    }
}
