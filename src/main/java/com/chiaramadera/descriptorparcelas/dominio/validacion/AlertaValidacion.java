package com.chiaramadera.descriptorparcelas.dominio.validacion;

import java.util.Objects;

/**
 * Un hallazgo de validación sobre una parcela (RN-09).
 *
 * @param codigo    identificador de la regla, por ejemplo {@code "V-01"}
 * @param severidad si es error o advertencia
 * @param mensaje   descripción en español lista para mostrar al usuario
 */
public record AlertaValidacion(String codigo, Severidad severidad, String mensaje) {

    public AlertaValidacion {
        codigo = requerido(codigo, "código de regla");
        severidad = Objects.requireNonNull(severidad, "Falta la severidad");
        mensaje = requerido(mensaje, "mensaje de validación");
    }

    public boolean esError() {
        return severidad == Severidad.ERROR;
    }

    private static String requerido(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta el " + campo);
        }
        return valor.strip();
    }
}
