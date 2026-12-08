package com.chiaramadera.descriptorparcelas.dominio.validacion;

import com.chiaramadera.descriptorparcelas.dominio.geometria.FormatoSuperficie;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Controla las reglas de validación geométricas y de datos de una parcela (HU-09, RN-09).
 *
 * <p>Reglas aplicadas:
 * <ul>
 *   <li><b>V-01</b> (error): suma de ángulos interiores igual a {@code (n − 2) × 180°}, con tolerancia de redondeo.
 *   <li><b>V-02</b> (error): superficie calculada igual a la declarada en el plano, si figura, con tolerancia en m².
 *   <li><b>V-07</b> (advertencia): todos los lados tienen lindero cargado (solo en {@link #validar(Parcela)}).
 *   <li><b>V-08</b> (error): el polígono no se cruza a sí mismo.
 * </ul>
 */
public final class ValidadorDeParcela {

    private static final int GRADOS_MEDIA_VUELTA = 180;
    private static final int SEGUNDOS_POR_GRADO = 3600;
    private static final int DECIMALES_SUPERFICIE = 2;
    private static final double EPSILON_GEOMETRICO = 1e-9;

    private final ToleranciasValidacion tolerancias;

    /** Con las tolerancias por defecto de RN-09 (5” y 1 m²). */
    public ValidadorDeParcela() {
        this(ToleranciasValidacion.POR_DEFECTO);
    }

    public ValidadorDeParcela(ToleranciasValidacion tolerancias) {
        this.tolerancias = Objects.requireNonNull(tolerancias, "Faltan las tolerancias de validación");
    }

    /** Ejecuta todas las reglas aplicables a la parcela, incluidos los linderos (V-01, V-02, V-08 y V-07). */
    public List<AlertaValidacion> validar(Parcela parcela) {
        Objects.requireNonNull(parcela, "Falta la parcela");
        List<AlertaValidacion> alertas = new ArrayList<>(validarGeometria(parcela));
        validarLinderos(parcela, alertas);
        return List.copyOf(alertas);
    }

    /**
     * Ejecuta solo las reglas geométricas y de superficie (V-01, V-02 y V-08), útil al analizar un plano antes de que
     * el usuario cargue los linderos.
     */
    public List<AlertaValidacion> validarGeometria(Parcela parcela) {
        Objects.requireNonNull(parcela, "Falta la parcela");
        List<AlertaValidacion> alertas = new ArrayList<>();
        validarCierreAngular(parcela, alertas);
        validarSuperficie(parcela, alertas);
        validarSinAutoInterseccion(parcela, alertas);
        return List.copyOf(alertas);
    }

    private void validarCierreAngular(Parcela parcela, List<AlertaValidacion> alertas) {
        int esperadoSegundos = (parcela.cantidadLados() - 2) * GRADOS_MEDIA_VUELTA * SEGUNDOS_POR_GRADO;
        Angulo suma = parcela.angulos().stream().reduce(new Angulo(0), Angulo::mas);
        int diferenciaSegundos = Math.abs(suma.totalSegundos() - esperadoSegundos);
        if (diferenciaSegundos > tolerancias.cierreAngularSegundos()) {
            Angulo esperado = new Angulo(esperadoSegundos);
            Angulo diferencia = new Angulo(diferenciaSegundos);
            String mensaje = "Error de cierre angular: los ángulos suman %s y deberían sumar %s (diferencia de %s)."
                    .formatted(suma, esperado, diferencia);
            alertas.add(new AlertaValidacion("V-01", Severidad.ERROR, mensaje));
        }
    }

    private void validarSuperficie(Parcela parcela, List<AlertaValidacion> alertas) {
        BigDecimal declarada = parcela.superficieDeclarada();
        if (declarada == null) {
            return;
        }
        BigDecimal calculada = parcela.superficieCalculada();
        BigDecimal diferencia = calculada.subtract(declarada).abs();
        if (diferencia.compareTo(tolerancias.superficieMetrosCuadrados()) > 0) {
            String mensaje = "La superficie calculada (%s) difiere de la escrita en el plano (%s) en %s m²."
                    .formatted(
                            FormatoSuperficie.formatear(calculada),
                            FormatoSuperficie.formatear(declarada),
                            diferencia
                                    .setScale(DECIMALES_SUPERFICIE, RoundingMode.HALF_UP)
                                    .toPlainString());
            alertas.add(new AlertaValidacion("V-02", Severidad.ERROR, mensaje));
        }
    }

    private static void validarLinderos(Parcela parcela, List<AlertaValidacion> alertas) {
        long sinLindero = parcela.lados().stream()
                .filter(lado -> lado.lindero() == null || lado.lindero().isBlank())
                .count();
        if (sinLindero == 1) {
            alertas.add(new AlertaValidacion(
                    "V-07",
                    Severidad.ADVERTENCIA,
                    "Un lado no tiene lindero: se puede generar igual, pero el texto no lo va a nombrar."));
        } else if (sinLindero > 1) {
            alertas.add(new AlertaValidacion(
                    "V-07",
                    Severidad.ADVERTENCIA,
                    "%d lados no tienen lindero: se puede generar igual, pero el texto no los va a nombrar."
                            .formatted(sinLindero)));
        }
    }

    private static void validarSinAutoInterseccion(Parcela parcela, List<AlertaValidacion> alertas) {
        List<Lado> lados = parcela.lados();
        int n = lados.size();
        for (int i = 0; i < n; i++) {
            for (int j = i + 2; j < n; j++) {
                if (i == 0 && j == n - 1) {
                    continue;
                }
                Lado primero = lados.get(i);
                Lado segundo = lados.get(j);
                if (segmentosSeCruzan(primero.desde(), primero.hasta(), segundo.desde(), segundo.hasta())) {
                    String mensaje = "El polígono se cruza a sí mismo entre los lados %s y %s."
                            .formatted(primero.nombre(), segundo.nombre());
                    alertas.add(new AlertaValidacion("V-08", Severidad.ERROR, mensaje));
                    return;
                }
            }
        }
    }

    private static boolean segmentosSeCruzan(Vertice a, Vertice b, Vertice c, Vertice d) {
        int o1 = orientacion(a, b, c);
        int o2 = orientacion(a, b, d);
        int o3 = orientacion(c, d, a);
        int o4 = orientacion(c, d, b);
        if (o1 != o2 && o3 != o4) {
            return true;
        }
        return (o1 == 0 && estaEnSegmento(a, c, b))
                || (o2 == 0 && estaEnSegmento(a, d, b))
                || (o3 == 0 && estaEnSegmento(c, a, d))
                || (o4 == 0 && estaEnSegmento(c, b, d));
    }

    private static int orientacion(Vertice p, Vertice q, Vertice r) {
        double producto = (q.x() - p.x()) * (r.y() - p.y()) - (q.y() - p.y()) * (r.x() - p.x());
        if (Math.abs(producto) <= EPSILON_GEOMETRICO) {
            return 0;
        }
        return producto > 0 ? 1 : -1;
    }

    private static boolean estaEnSegmento(Vertice a, Vertice punto, Vertice b) {
        return punto.x() >= Math.min(a.x(), b.x()) - EPSILON_GEOMETRICO
                && punto.x() <= Math.max(a.x(), b.x()) + EPSILON_GEOMETRICO
                && punto.y() >= Math.min(a.y(), b.y()) - EPSILON_GEOMETRICO
                && punto.y() <= Math.max(a.y(), b.y()) + EPSILON_GEOMETRICO;
    }
}
