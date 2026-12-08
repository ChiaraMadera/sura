package com.chiaramadera.descriptorparcelas.dominio.descripcion;

import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Frases parametrizables que usa {@link GeneradorDescripcion} para armar el párrafo de cada parcela (RF-24).
 *
 * <p>Permite ajustar la redacción de la oficina desde configuración externa sin tocar el código. Cualquier clave
 * omitida conserva el texto de {@link #POR_DEFECTO}.
 */
public record PlantillaDescripcion(
        String encabezadoBase,
        String encabezadoLugar,
        String encabezadoRuralCierre,
        String encabezadoJurisdiccion,
        String encabezadoCalleYDesignacion,
        String encabezadoManzanaOficial,
        String encabezadoUrbanoCierre,
        String primerLado,
        String ladoConRumbo,
        String ladoSinRumbo,
        String tramoIntermedio,
        String tramoCierre,
        String linderoSimple,
        String linderoAgrupado,
        String cierreSuperficie) {

    /** La redacción estándar del Estudio (RN-07 y RN-08). */
    public static final PlantillaDescripcion POR_DEFECTO = new PlantillaDescripcion(
            "Inmueble ubicado en el Departamento {departamento}, Pedanía {pedania}",
            ", Lugar denominado {lugar}",
            ", que se designa como {designacion}, se describe como parcela de {cantidadLados} lados que ",
            ", {tipoJurisdiccion} de {jurisdiccion}",
            ", calle {calle}, designado como {designacion}",
            " de la MANZANA OFICIAL {manzanaOficial}",
            " que se describe como sigue: PARCELA de {cantidadLados} lados que ",
            "partiendo del vértice {desde} con rumbo {rumbo}",
            "; desde el vértice {desde} con rumbo {rumbo} y ángulo de {angulo}",
            "; desde el vértice {desde} con ángulo de {angulo}",
            " hasta el vértice {hasta} mide {medida}m (Lado {lado})",
            " hasta el vértice inicial {hasta}, cerrando la figura con un ángulo de {angulo}, mide {medida}m (Lado {lado})",
            " colindando con {lindero}",
            " colindando estos {cantidad} lados con {lindero}",
            ". Formando una SUPERFICIE de {superficie}.");

    public PlantillaDescripcion {
        Objects.requireNonNull(encabezadoBase, "Falta encabezadoBase");
        Objects.requireNonNull(encabezadoLugar, "Falta encabezadoLugar");
        Objects.requireNonNull(encabezadoRuralCierre, "Falta encabezadoRuralCierre");
        Objects.requireNonNull(encabezadoJurisdiccion, "Falta encabezadoJurisdiccion");
        Objects.requireNonNull(encabezadoCalleYDesignacion, "Falta encabezadoCalleYDesignacion");
        Objects.requireNonNull(encabezadoManzanaOficial, "Falta encabezadoManzanaOficial");
        Objects.requireNonNull(encabezadoUrbanoCierre, "Falta encabezadoUrbanoCierre");
        Objects.requireNonNull(primerLado, "Falta primerLado");
        Objects.requireNonNull(ladoConRumbo, "Falta ladoConRumbo");
        Objects.requireNonNull(ladoSinRumbo, "Falta ladoSinRumbo");
        Objects.requireNonNull(tramoIntermedio, "Falta tramoIntermedio");
        Objects.requireNonNull(tramoCierre, "Falta tramoCierre");
        Objects.requireNonNull(linderoSimple, "Falta linderoSimple");
        Objects.requireNonNull(linderoAgrupado, "Falta linderoAgrupado");
        Objects.requireNonNull(cierreSuperficie, "Falta cierreSuperficie");
    }

    /**
     * Crea una plantilla sobrescribiendo solo las claves presentes y no vacías del mapa; el resto toma
     * {@link #POR_DEFECTO}.
     */
    public static PlantillaDescripcion desdeMapa(Map<String, @Nullable String> ajustes) {
        Objects.requireNonNull(ajustes, "Faltan los ajustes de plantilla");
        return new PlantillaDescripcion(
                valorO(ajustes.get("encabezado-base"), POR_DEFECTO.encabezadoBase),
                valorO(ajustes.get("encabezado-lugar"), POR_DEFECTO.encabezadoLugar),
                valorO(ajustes.get("encabezado-rural-cierre"), POR_DEFECTO.encabezadoRuralCierre),
                valorO(ajustes.get("encabezado-jurisdiccion"), POR_DEFECTO.encabezadoJurisdiccion),
                valorO(ajustes.get("encabezado-calle-y-designacion"), POR_DEFECTO.encabezadoCalleYDesignacion),
                valorO(ajustes.get("encabezado-manzana-oficial"), POR_DEFECTO.encabezadoManzanaOficial),
                valorO(ajustes.get("encabezado-urbano-cierre"), POR_DEFECTO.encabezadoUrbanoCierre),
                valorO(ajustes.get("primer-lado"), POR_DEFECTO.primerLado),
                valorO(ajustes.get("lado-con-rumbo"), POR_DEFECTO.ladoConRumbo),
                valorO(ajustes.get("lado-sin-rumbo"), POR_DEFECTO.ladoSinRumbo),
                valorO(ajustes.get("tramo-intermedio"), POR_DEFECTO.tramoIntermedio),
                valorO(ajustes.get("tramo-cierre"), POR_DEFECTO.tramoCierre),
                valorO(ajustes.get("lindero-simple"), POR_DEFECTO.linderoSimple),
                valorO(ajustes.get("lindero-agrupado"), POR_DEFECTO.linderoAgrupado),
                valorO(ajustes.get("cierre-superficie"), POR_DEFECTO.cierreSuperficie));
    }

    private static String valorO(@Nullable String valor, String porDefecto) {
        return (valor == null || valor.isEmpty()) ? porDefecto : valor;
    }
}
