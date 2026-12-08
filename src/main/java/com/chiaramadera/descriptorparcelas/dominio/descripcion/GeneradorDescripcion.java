package com.chiaramadera.descriptorparcelas.dominio.descripcion;

import com.chiaramadera.descriptorparcelas.dominio.geometria.FormatoSuperficie;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Arma el texto de la descripción de una parcela con la redacción de la oficina (RN-07 y RN-08).
 *
 * <p>Un solo párrafo: encabezado, un tramo por lado (el primero sin ángulo, el último volviendo al vértice inicial y
 * "cerrando la figura" con el ángulo de ese vértice) y la superficie. El recorrido empieza en el primer vértice de la
 * parcela; para empezar por otro, usar {@link Parcela#empezandoDesde(String)}.
 */
public final class GeneradorDescripcion {

    /** Las medidas van siempre con 2 decimales, redondeadas como en los cálculos (RN-03): {@code 200.00m}. */
    private static final int DECIMALES_MEDIDA = 2;

    private static final List<String> CANTIDADES_EN_LETRAS =
            List.of("dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez");

    private final PlantillaDescripcion plantilla;

    /** Con la plantilla estándar de la oficina. */
    public GeneradorDescripcion() {
        this(PlantillaDescripcion.POR_DEFECTO);
    }

    /** Con una plantilla ajustada (RF-24). */
    public GeneradorDescripcion(PlantillaDescripcion plantilla) {
        this.plantilla = Objects.requireNonNull(plantilla, "Falta la plantilla de descripción");
    }

    /** Con las opciones por defecto. */
    public String generar(Parcela parcela) {
        return generar(parcela, OpcionesDescripcion.POR_DEFECTO);
    }

    /** @throws IllegalArgumentException si la parcela no tiene los datos del encabezado */
    public String generar(Parcela parcela, OpcionesDescripcion opciones) {
        Objects.requireNonNull(opciones, "Faltan las opciones");
        DatosEncabezado encabezado = parcela.encabezado();
        if (encabezado == null) {
            throw new IllegalArgumentException(
                    "Faltan los datos del encabezado: departamento, pedanía y designación del inmueble");
        }
        StringBuilder texto = new StringBuilder();
        escribirEncabezado(texto, encabezado, parcela.cantidadLados());
        List<Lado> lados = parcela.lados();
        for (int i = 0; i < lados.size(); i++) {
            escribirLado(texto, parcela, i, opciones);
            escribirLindero(texto, lados, i, opciones);
        }
        texto.append(plantilla
                .cierreSuperficie()
                .replace("{superficie}", FormatoSuperficie.formatear(parcela.superficieCalculada())));
        return texto.toString();
    }

    private void escribirEncabezado(StringBuilder texto, DatosEncabezado encabezado, int cantidadLados) {
        texto.append(plantilla
                .encabezadoBase()
                .replace("{departamento}", unaLinea(encabezado.departamento()))
                .replace("{pedania}", unaLinea(encabezado.pedania())));
        if (encabezado.esUrbano()) {
            escribirEncabezadoUrbano(texto, encabezado, cantidadLados);
        } else {
            escribirEncabezadoRural(texto, encabezado, cantidadLados);
        }
    }

    private void escribirEncabezadoRural(StringBuilder texto, DatosEncabezado encabezado, int cantidadLados) {
        String lugar = encabezado.lugar();
        if (lugar != null) {
            texto.append(plantilla.encabezadoLugar().replace("{lugar}", unaLinea(lugar)));
        }
        texto.append(plantilla
                .encabezadoRuralCierre()
                .replace("{designacion}", unaLinea(encabezado.designacion()))
                .replace("{cantidadLados}", String.valueOf(cantidadLados)));
    }

    private void escribirEncabezadoUrbano(StringBuilder texto, DatosEncabezado encabezado, int cantidadLados) {
        String jurisdiccion = encabezado.jurisdiccion();
        if (jurisdiccion != null) {
            texto.append(plantilla
                    .encabezadoJurisdiccion()
                    .replace(
                            "{tipoJurisdiccion}",
                            Objects.requireNonNull(encabezado.tipoJurisdiccion())
                                    .texto())
                    .replace("{jurisdiccion}", unaLinea(jurisdiccion)));
        }
        texto.append(plantilla
                .encabezadoCalleYDesignacion()
                .replace("{calle}", unaLinea(Objects.requireNonNull(encabezado.calle())))
                .replace("{designacion}", unaLinea(encabezado.designacion())));
        String manzanaOficial = encabezado.manzanaOficial();
        if (manzanaOficial != null) {
            texto.append(plantilla.encabezadoManzanaOficial().replace("{manzanaOficial}", unaLinea(manzanaOficial)));
        }
        texto.append(plantilla.encabezadoUrbanoCierre().replace("{cantidadLados}", String.valueOf(cantidadLados)));
    }

    /**
     * Primer lado: {@code partiendo del vértice A con rumbo este hasta el vértice B mide 200.00m (Lado A-B)}. Los
     * siguientes empiezan con {@code ; desde el vértice B con rumbo sud y ángulo de 90º00’00”}. El último vuelve al
     * vértice inicial y agrega el ángulo de ese vértice.
     */
    private void escribirLado(StringBuilder texto, Parcela parcela, int indice, OpcionesDescripcion opciones) {
        Lado lado = parcela.lados().get(indice);
        boolean primero = indice == 0;
        boolean ultimo = indice == parcela.cantidadLados() - 1;
        String desde = lado.desde().nombre();
        String hasta = lado.hasta().nombre();
        String medida =
                lado.medida().setScale(DECIMALES_MEDIDA, RoundingMode.HALF_UP).toPlainString();
        if (primero) {
            texto.append(plantilla
                    .primerLado()
                    .replace("{desde}", desde)
                    .replace("{rumbo}", lado.rumbo().texto()));
        } else {
            String angulo = formatearAngulo(parcela.angulos().get(indice), opciones);
            String formatoLado = opciones.rumboEnTodosLosLados() ? plantilla.ladoConRumbo() : plantilla.ladoSinRumbo();
            texto.append(formatoLado
                    .replace("{desde}", desde)
                    .replace("{rumbo}", lado.rumbo().texto())
                    .replace("{angulo}", angulo));
        }
        if (ultimo) {
            String anguloCierre = formatearAngulo(parcela.angulos().getFirst(), opciones);
            texto.append(plantilla
                    .tramoCierre()
                    .replace("{hasta}", hasta)
                    .replace("{angulo}", anguloCierre)
                    .replace("{medida}", medida)
                    .replace("{lado}", lado.nombre()));
        } else {
            texto.append(plantilla
                    .tramoIntermedio()
                    .replace("{hasta}", hasta)
                    .replace("{medida}", medida)
                    .replace("{lado}", lado.nombre()));
        }
    }

    private static String formatearAngulo(Angulo angulo, OpcionesDescripcion opciones) {
        return switch (opciones.formatoAngulo()) {
            case GRADOS_MINUTOS_SEGUNDOS -> angulo.toString();
            case GRADOS_MINUTOS -> angulo.enGradosYMinutos();
        };
    }

    /**
     * Escribe el lindero del lado, salvo que el lado siguiente tenga el mismo y se estén agrupando: en ese caso se
     * escribe una sola vez, en el último lado del grupo ("colindando estos tres lados con Camino público"). Los grupos
     * no siguen del último lado al primero, porque el texto termina ahí.
     */
    private void escribirLindero(StringBuilder texto, List<Lado> lados, int indice, OpcionesDescripcion opciones) {
        String lindero = limpio(lados.get(indice).lindero());
        if (lindero == null) {
            return;
        }
        if (!opciones.agruparLinderos()) {
            texto.append(plantilla.linderoSimple().replace("{lindero}", lindero));
            return;
        }
        boolean siguienteIgual = indice + 1 < lados.size()
                && lindero.equals(limpio(lados.get(indice + 1).lindero()));
        if (siguienteIgual) {
            return;
        }
        int enElGrupo = 1;
        while (indice - enElGrupo >= 0
                && lindero.equals(limpio(lados.get(indice - enElGrupo).lindero()))) {
            enElGrupo++;
        }
        if (enElGrupo == 1) {
            texto.append(plantilla.linderoSimple().replace("{lindero}", lindero));
        } else {
            texto.append(plantilla
                    .linderoAgrupado()
                    .replace("{cantidad}", cantidadEnTexto(enElGrupo))
                    .replace("{lindero}", lindero));
        }
    }

    /** "dos" a "diez" en letras; desde 11, el número ("colindando estos 12 lados"). */
    static String cantidadEnTexto(int cantidad) {
        if (cantidad >= 2 && cantidad <= 10) {
            return CANTIDADES_EN_LETRAS.get(cantidad - 2);
        }
        return String.valueOf(cantidad);
    }

    /** El lindero en una línea (ver {@link #unaLinea(String)}), o nulo si está vacío. */
    private static @Nullable String limpio(@Nullable String lindero) {
        if (lindero == null) {
            return null;
        }
        String enUnaLinea = unaLinea(lindero);
        return enUnaLinea.isEmpty() ? null : enUnaLinea;
    }

    /**
     * El texto sin espacios al principio ni al final y con un solo espacio entre palabras: los saltos de línea y los
     * espacios repetidos que cargue el usuario no deben partir el párrafo ni dejar dobles espacios. Recorre el texto una
     * vez, sin expresiones regulares (convención para texto que carga el usuario).
     */
    static String unaLinea(String texto) {
        StringBuilder limpio = new StringBuilder(texto.length());
        boolean espacioPendiente = false;
        for (int i = 0; i < texto.length(); i++) {
            char caracter = texto.charAt(i);
            if (Character.isWhitespace(caracter)) {
                espacioPendiente = !limpio.isEmpty();
            } else {
                if (espacioPendiente) {
                    limpio.append(' ');
                    espacioPendiente = false;
                }
                limpio.append(caracter);
            }
        }
        return limpio.toString();
    }
}
