package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Completa automáticamente los linderos compartidos entre lotes de un mismo plano de subdivisión (HU-10, RF-30, RN-08).
 *
 * <p>Dos lados se consideran vecinos cuando son colineales (dentro de la tolerancia geométrica) y se superponen en un
 * tramo de longitud significativa, no solo en un vértice.
 */
public final class DetectorDeLinderosVecinos {

    /** Tolerancia por defecto para considerar dos lados colineales y superpuestos, en metros. */
    public static final double TOLERANCIA_METROS = 0.05;

    private static final String PREFIJO_LOTE = "lote ";

    private final double toleranciaMetros;

    /** Un lote detectado con su designación opcional (por ejemplo {@code "2"} o {@code "9999-0002"}). */
    public record Lote(Parcela parcela, @Nullable String designacion) {
        public Lote {
            Objects.requireNonNull(parcela, "Falta la parcela");
        }
    }

    public DetectorDeLinderosVecinos() {
        this(TOLERANCIA_METROS);
    }

    public DetectorDeLinderosVecinos(double toleranciaMetros) {
        if (toleranciaMetros < 0) {
            throw new IllegalArgumentException("La tolerancia no puede ser negativa");
        }
        this.toleranciaMetros = toleranciaMetros;
    }

    /**
     * Devuelve las parcelas con los linderos compartidos completados ({@code "Lote X del mismo plano"}). Respeta los
     * linderos que ya estuvieran cargados.
     */
    public List<Parcela> completarLinderos(List<Lote> lotes) {
        Objects.requireNonNull(lotes, "Faltan los lotes");
        if (lotes.size() < 2) {
            return lotes.stream().map(Lote::parcela).toList();
        }
        List<Parcela> resultado = new ArrayList<>(lotes.size());
        for (int i = 0; i < lotes.size(); i++) {
            resultado.add(completarLote(lotes, i));
        }
        return List.copyOf(resultado);
    }

    private Parcela completarLote(List<Lote> lotes, int indiceLote) {
        Parcela parcela = lotes.get(indiceLote).parcela();
        List<Lado> lados = parcela.lados();
        List<@Nullable String> linderos = new ArrayList<>(lados.size());
        boolean cambio = false;
        for (Lado lado : lados) {
            if (lado.lindero() != null && !lado.lindero().isBlank()) {
                linderos.add(lado.lindero());
                continue;
            }
            List<String> vecinos = buscarVecinos(lotes, indiceLote, lado);
            if (!vecinos.isEmpty()) {
                linderos.add(redactarLindero(vecinos));
                cambio = true;
            } else {
                linderos.add(lado.lindero());
            }
        }
        return cambio ? parcela.conLinderos(linderos) : parcela;
    }

    private List<String> buscarVecinos(List<Lote> lotes, int indicePropio, Lado lado) {
        record Coincidencia(double posicion, String nombre) {}
        List<Coincidencia> coincidencias = new ArrayList<>();
        for (int j = 0; j < lotes.size(); j++) {
            if (j == indicePropio) {
                continue;
            }
            double posicion = posicionDeSolapamiento(lado, lotes.get(j).parcela());
            if (posicion >= 0) {
                coincidencias.add(
                        new Coincidencia(posicion, nombreDeLote(lotes.get(j).designacion(), j)));
            }
        }
        coincidencias.sort(Comparator.comparingDouble(Coincidencia::posicion));
        LinkedHashSet<String> nombresUnicos = new LinkedHashSet<>();
        for (Coincidencia coincidencia : coincidencias) {
            nombresUnicos.add(coincidencia.nombre());
        }
        return List.copyOf(nombresUnicos);
    }

    private double posicionDeSolapamiento(Lado lado, Parcela vecina) {
        double mejorPosicion = -1;
        for (Lado otro : vecina.lados()) {
            double posicion = inicioSolapamientoColineal(lado.desde(), lado.hasta(), otro.desde(), otro.hasta());
            if (posicion >= 0 && (mejorPosicion < 0 || posicion < mejorPosicion)) {
                mejorPosicion = posicion;
            }
        }
        return mejorPosicion;
    }

    /**
     * Devuelve la distancia desde {@code a} donde empieza el solapamiento con {@code c-d} si ambos segmentos son
     * colineales y se superponen más que {@link #toleranciaMetros}; si no, devuelve {@code -1}.
     */
    private double inicioSolapamientoColineal(Vertice a, Vertice b, Vertice c, Vertice d) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double longitud = Math.hypot(dx, dy);
        if (longitud <= toleranciaMetros) {
            return -1;
        }
        double ux = dx / longitud;
        double uy = dy / longitud;
        double distC = Math.abs((c.x() - a.x()) * uy - (c.y() - a.y()) * ux);
        double distD = Math.abs((d.x() - a.x()) * uy - (d.y() - a.y()) * ux);
        if (distC > toleranciaMetros || distD > toleranciaMetros) {
            return -1;
        }
        double tC = (c.x() - a.x()) * ux + (c.y() - a.y()) * uy;
        double tD = (d.x() - a.x()) * ux + (d.y() - a.y()) * uy;
        double inicio = Math.max(0.0, Math.min(tC, tD));
        double fin = Math.min(longitud, Math.max(tC, tD));
        return (fin - inicio) > toleranciaMetros ? inicio : -1;
    }

    private static String nombreDeLote(@Nullable String designacion, int indice) {
        if (designacion == null || designacion.isBlank()) {
            return "Lote " + (indice + 1);
        }
        String limpia = designacion.strip();
        if (limpia.length() >= PREFIJO_LOTE.length()
                && limpia.regionMatches(true, 0, PREFIJO_LOTE, 0, PREFIJO_LOTE.length())) {
            return limpia;
        }
        return "Lote " + limpia;
    }

    private static String redactarLindero(List<String> vecinos) {
        if (vecinos.size() == 1) {
            return vecinos.getFirst() + " del mismo plano";
        }
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < vecinos.size(); i++) {
            if (i > 0) {
                texto.append(i == vecinos.size() - 1 ? " y " : ", ");
            }
            texto.append("en parte con ").append(vecinos.get(i));
        }
        return texto.append(" del mismo plano").toString();
    }
}
