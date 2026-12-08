package com.chiaramadera.descriptorparcelas.dominio.descripcion;

/** Con qué precisión se escriben los ángulos en la descripción (RN-05). */
public enum FormatoAngulo {
    /** Grados, minutos y segundos: {@code 90º07’22”}. */
    GRADOS_MINUTOS_SEGUNDOS,
    /** Grados y minutos, redondeados al minuto más cercano: {@code 90º07’}. */
    GRADOS_MINUTOS
}
