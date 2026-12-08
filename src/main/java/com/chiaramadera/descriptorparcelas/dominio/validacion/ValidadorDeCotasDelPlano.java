package com.chiaramadera.descriptorparcelas.dominio.validacion;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import com.chiaramadera.descriptorparcelas.dominio.geometria.FormatoNumero;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Compara las medidas y ángulos escritos como texto en el plano contra los valores calculados de la parcela
 * (RF-27 · RN-09: V-03 y V-04).
 */
public final class ValidadorDeCotasDelPlano {

    private static final int DECIMALES_MEDIDA = 2;
    private static final double FACTOR_ALTURA_MEDIDA = 20.0;
    private static final double FACTOR_LADO_MEDIDA = 0.6;
    private static final double FACTOR_ALTURA_ANGULO = 15.0;
    private static final double FACTOR_LADO_ANGULO = 0.45;
    private static final int MEDIO_MINUTO_SEGUNDOS = 30;

    /** Grados y minutos sin segundos, por ejemplo {@code 70º42'} o {@code 109°18’}. */
    private static final Pattern FORMATO_GM =
            Pattern.compile("^\\s*+(\\d{1,3})\\s*+[°º]\\s*+(\\d{1,2})\\s*+['’′]\\s*+$");

    private final ToleranciasValidacion tolerancias;

    private record CotaMedida(String desde, String hasta, BigDecimal valor, Punto posicion, double altura) {}

    private record CotaAngulo(Angulo angulo, boolean conSegundos, Punto posicion, double altura) {}

    public ValidadorDeCotasDelPlano() {
        this(ToleranciasValidacion.POR_DEFECTO);
    }

    public ValidadorDeCotasDelPlano(ToleranciasValidacion tolerancias) {
        this.tolerancias = Objects.requireNonNull(tolerancias, "Faltan las tolerancias de validación");
    }

    /** Devuelve advertencias V-03 (medidas) y V-04 (ángulos) para las cotas del dibujo que difieran de lo calculado. */
    public List<AlertaValidacion> validar(Parcela parcela, Dibujo dibujo) {
        Objects.requireNonNull(parcela, "Falta la parcela");
        Objects.requireNonNull(dibujo, "Falta el dibujo");
        List<AlertaValidacion> alertas = new ArrayList<>();
        validarMedidas(parcela, extraerMedidas(dibujo), alertas);
        validarAngulos(parcela, extraerAngulos(dibujo), alertas);
        return List.copyOf(alertas);
    }

    private void validarMedidas(Parcela parcela, List<CotaMedida> cotas, List<AlertaValidacion> alertas) {
        if (cotas.isEmpty()) {
            return;
        }
        for (Lado lado : parcela.lados()) {
            CotaMedida cota = medidaMasCercana(lado, cotas);
            if (cota == null) {
                continue;
            }
            BigDecimal diferencia = cota.valor().subtract(lado.medida()).abs();
            if (diferencia.compareTo(tolerancias.medidaEscritaMetros()) > 0) {
                String mensaje = "El lado %s figura en el plano con %sm y mide %sm (diferencia de %sm)."
                        .formatted(
                                lado.nombre(),
                                formatearMedida(cota.valor()),
                                formatearMedida(lado.medida()),
                                formatearMedida(diferencia));
                alertas.add(new AlertaValidacion("V-03", Severidad.ADVERTENCIA, mensaje));
            }
        }
    }

    private void validarAngulos(Parcela parcela, List<CotaAngulo> cotas, List<AlertaValidacion> alertas) {
        if (cotas.isEmpty()) {
            return;
        }
        List<Vertice> vertices = parcela.vertices();
        List<Lado> lados = parcela.lados();
        int n = vertices.size();
        for (int i = 0; i < n; i++) {
            Vertice vertice = vertices.get(i);
            double ladoAnterior = lados.get((i - 1 + n) % n).medida().doubleValue();
            double ladoSiguiente = lados.get(i).medida().doubleValue();
            double ladoCorto = Math.min(ladoAnterior, ladoSiguiente);
            CotaAngulo cota = anguloMasCercano(vertices, i, ladoCorto, cotas);
            if (cota == null) {
                continue;
            }
            Angulo calculado = parcela.angulos().get(i);
            if (difiereAngulo(cota, calculado)) {
                String escrito = cota.conSegundos()
                        ? cota.angulo().toString()
                        : cota.angulo().enGradosYMinutos();
                String esperado = cota.conSegundos() ? calculado.toString() : calculado.enGradosYMinutos();
                String mensaje = "El ángulo en el vértice %s figura en el plano como %s y el calculado es %s."
                        .formatted(vertice.nombre(), escrito, esperado);
                alertas.add(new AlertaValidacion("V-04", Severidad.ADVERTENCIA, mensaje));
            }
        }
    }

    private boolean difiereAngulo(CotaAngulo cota, Angulo calculado) {
        int diferencia = Math.abs(cota.angulo().totalSegundos() - calculado.totalSegundos());
        int limite = cota.conSegundos()
                ? tolerancias.anguloEscritoSegundos()
                : MEDIO_MINUTO_SEGUNDOS + tolerancias.anguloEscritoSegundos();
        return diferencia > limite;
    }

    private static @Nullable CotaMedida medidaMasCercana(Lado lado, List<CotaMedida> cotas) {
        String desde = lado.desde().nombre();
        String hasta = lado.hasta().nombre();
        double medioX = (lado.desde().x() + lado.hasta().x()) / 2.0;
        double medioY = (lado.desde().y() + lado.hasta().y()) / 2.0;
        double longitud = lado.medida().doubleValue();

        CotaMedida mejor = null;
        double mejorDistancia = Double.POSITIVE_INFINITY;
        for (CotaMedida cota : cotas) {
            if (!coincidenVertices(desde, hasta, cota.desde(), cota.hasta())) {
                continue;
            }
            double distancia =
                    Math.hypot(cota.posicion().x() - medioX, cota.posicion().y() - medioY);
            double limite = Math.max(longitud * FACTOR_LADO_MEDIDA, cota.altura() * FACTOR_ALTURA_MEDIDA);
            if (distancia <= limite && distancia < mejorDistancia) {
                mejorDistancia = distancia;
                mejor = cota;
            }
        }
        return mejor;
    }

    private static @Nullable CotaAngulo anguloMasCercano(
            List<Vertice> vertices, int indice, double ladoCorto, List<CotaAngulo> cotas) {
        Vertice vertice = vertices.get(indice);
        CotaAngulo mejor = null;
        double mejorDistancia = Double.POSITIVE_INFINITY;
        for (CotaAngulo cota : cotas) {
            if (!estaDentroDelPoligono(cota.posicion(), vertices)) {
                continue;
            }
            double distancia = Math.hypot(
                    cota.posicion().x() - vertice.x(), cota.posicion().y() - vertice.y());
            double limite = Math.max(cota.altura() * FACTOR_ALTURA_ANGULO, ladoCorto * FACTOR_LADO_ANGULO);
            if (distancia > limite || distancia >= mejorDistancia) {
                continue;
            }
            if (esElVerticeMasCercano(cota.posicion(), vertices, indice, distancia)) {
                mejorDistancia = distancia;
                mejor = cota;
            }
        }
        return mejor;
    }

    private static boolean esElVerticeMasCercano(
            Punto punto, List<Vertice> vertices, int indice, double distanciaAlIndice) {
        for (int j = 0; j < vertices.size(); j++) {
            if (j == indice) {
                continue;
            }
            Vertice otro = vertices.get(j);
            if (Math.hypot(punto.x() - otro.x(), punto.y() - otro.y()) < distanciaAlIndice) {
                return false;
            }
        }
        return true;
    }

    private static boolean estaDentroDelPoligono(Punto punto, List<Vertice> vertices) {
        boolean dentro = false;
        int n = vertices.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = vertices.get(i).x();
            double yi = vertices.get(i).y();
            double xj = vertices.get(j).x();
            double yj = vertices.get(j).y();
            boolean cruza =
                    (yi > punto.y()) != (yj > punto.y()) && punto.x() < (xj - xi) * (punto.y() - yi) / (yj - yi) + xi;
            if (cruza) {
                dentro = !dentro;
            }
        }
        return dentro;
    }

    private static boolean coincidenVertices(String a1, String b1, String a2, String b2) {
        return (a1.equalsIgnoreCase(a2) && b1.equalsIgnoreCase(b2))
                || (a1.equalsIgnoreCase(b2) && b1.equalsIgnoreCase(a2));
    }

    private static List<CotaMedida> extraerMedidas(Dibujo dibujo) {
        List<CotaMedida> resultado = new ArrayList<>();
        for (Texto texto : dibujo.textos()) {
            CotaMedida cota = parsearMedida(texto);
            if (cota != null) {
                resultado.add(cota);
            }
        }
        return resultado;
    }

    /**
     * Lee textos con el formato {@code "A-B=1500.09"} o {@code "C-C1 = 56,00 m"} en tiempo lineal, sin expresiones
     * regulares con retroceso.
     */
    static @Nullable CotaMedida parsearMedida(Texto texto) {
        String contenido = texto.contenido().strip();
        int igual = contenido.indexOf('=');
        if (igual <= 0 || igual == contenido.length() - 1 || contenido.indexOf('=', igual + 1) >= 0) {
            return null;
        }
        String ladoTexto = contenido.substring(0, igual).strip();
        int guion = ladoTexto.indexOf('-');
        if (guion <= 0 || guion == ladoTexto.length() - 1 || ladoTexto.indexOf('-', guion + 1) >= 0) {
            return null;
        }
        String desde = ladoTexto.substring(0, guion).strip();
        String hasta = ladoTexto.substring(guion + 1).strip();
        if (desde.isEmpty() || hasta.isEmpty()) {
            return null;
        }
        String numeroTexto = contenido.substring(igual + 1).strip();
        if (numeroTexto.endsWith("m") || numeroTexto.endsWith("M")) {
            numeroTexto = numeroTexto.substring(0, numeroTexto.length() - 1).strip();
        }
        try {
            BigDecimal valor = FormatoNumero.parse(numeroTexto);
            return valor.signum() > 0 ? new CotaMedida(desde, hasta, valor, texto.posicion(), texto.altura()) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static List<CotaAngulo> extraerAngulos(Dibujo dibujo) {
        List<CotaAngulo> resultado = new ArrayList<>();
        for (Texto texto : dibujo.textos()) {
            CotaAngulo cota = parsearAngulo(texto);
            if (cota != null) {
                resultado.add(cota);
            }
        }
        return resultado;
    }

    private static @Nullable CotaAngulo parsearAngulo(Texto texto) {
        String contenido = texto.contenido().strip();
        if (contenido.isEmpty()) {
            return null;
        }
        try {
            return new CotaAngulo(Angulo.parse(contenido), true, texto.posicion(), texto.altura());
        } catch (IllegalArgumentException ignorado) {
            Matcher m = FORMATO_GM.matcher(contenido);
            if (!m.matches()) {
                return null;
            }
            try {
                Angulo angulo = Angulo.deGms(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), 0);
                return new CotaAngulo(angulo, false, texto.posicion(), texto.altura());
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    private static String formatearMedida(BigDecimal medida) {
        return medida.setScale(DECIMALES_MEDIDA, RoundingMode.HALF_UP).toPlainString();
    }
}
