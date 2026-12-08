package com.chiaramadera.descriptorparcelas.dominio.validacion;

/** Gravedad de una alerta de validación (RN-09). */
public enum Severidad {
    /** Algo no cierra o es geométricamente inválido; exige confirmación antes de generar. */
    ERROR,
    /** Dato faltante o diferencia menor; se informa pero no exige confirmación. */
    ADVERTENCIA
}
