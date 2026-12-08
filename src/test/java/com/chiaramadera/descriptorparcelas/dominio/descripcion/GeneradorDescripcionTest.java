package com.chiaramadera.descriptorparcelas.dominio.descripcion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Origen;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.TipoJurisdiccion;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GeneradorDescripcionTest {

    private static final DatosEncabezado ENCABEZADO = new DatosEncabezado("CORDOBA", "TEST", null, "LOTE 1-1");

    private final GeneradorDescripcion generador = new GeneradorDescripcion();

    /** Rectángulo de 200 × 100 m recorrido en sentido horario desde A, arriba a la izquierda. */
    private static Parcela rectangulo(String... linderos) {
        List<Vertice> vertices = List.of(
                new Vertice("A", 0, 100), new Vertice("B", 200, 100), new Vertice("C", 200, 0), new Vertice("D", 0, 0));
        List<String> linderosPorLado = new ArrayList<>(Arrays.asList(linderos));
        while (linderosPorLado.size() < vertices.size()) {
            linderosPorLado.add(null);
        }
        return new CalculadoraGeometrica().construir(ENCABEZADO, vertices, linderosPorLado, null);
    }

    @Test
    void redactaLaDescripcionCompletaConLaPlantillaDeLaOficina() {
        String texto = generador.generar(rectangulo());

        assertThat(texto)
                .isEqualTo("Inmueble ubicado en el Departamento CORDOBA, Pedanía TEST, que se designa como LOTE 1-1, se"
                        + " describe como parcela de 4 lados que partiendo del vértice A con rumbo este hasta el vértice B"
                        + " mide 200.00m (Lado A-B); desde el vértice B con rumbo sud y ángulo de 90º00’00” hasta el"
                        + " vértice C mide 100.00m (Lado B-C); desde el vértice C con rumbo oeste y ángulo de 90º00’00”"
                        + " hasta el vértice D mide 200.00m (Lado C-D); desde el vértice D con rumbo norte y ángulo de"
                        + " 90º00’00” hasta el vértice inicial A, cerrando la figura con un ángulo de 90º00’00”, mide"
                        + " 100.00m (Lado D-A). Formando una SUPERFICIE de 2Has 0.00m2.");
    }

    @Test
    void incluyeElLugarSiLoHay() {
        Parcela parcela =
                rectangulo().conEncabezado(new DatosEncabezado("CORDOBA", "TEST", "PARAJE DE PRUEBA", "LOTE 1-1"));

        assertThat(generador.generar(parcela))
                .contains("Pedanía TEST, Lugar denominado PARAJE DE PRUEBA, que se designa como LOTE 1-1,");
    }

    @Test
    void elEncabezadoQuedaEnUnaSolaLineaSinEspaciosDeMas() {
        Parcela parcela = rectangulo()
                .conEncabezado(new DatosEncabezado("SAN  JUSTO", "PEDANIA\tUNO", "PARAJE\nDE\r\nPRUEBA", "LOTE  1-1"));

        String texto = generador.generar(parcela);

        assertThat(texto)
                .startsWith("Inmueble ubicado en el Departamento SAN JUSTO, Pedanía PEDANIA UNO, Lugar denominado"
                        + " PARAJE DE PRUEBA, que se designa como LOTE 1-1, se describe")
                .doesNotContain("  ", "\n", "\r", "\t");
    }

    @Test
    void redactaElEncabezadoUrbanoYOmiteHectareasSiEsMenorAUnaHectarea() {
        DatosEncabezado urbano = DatosEncabezado.urbano(
                "TERCERO ARRIBA", "PUNTA DEL AGUA", "HERNANDO", "DORREGO s/n", "106", "LOTE 102");
        List<Vertice> vertices = List.of(
                new Vertice("A", 0, 30), new Vertice("B", 20, 30), new Vertice("C", 20, 0), new Vertice("D", 0, 0));
        Parcela parcela = new CalculadoraGeometrica()
                .construir(urbano, vertices, Arrays.asList("Calle Dorrego", null, null, null), null);

        String texto = generador.generar(parcela);

        assertThat(texto)
                .startsWith("Inmueble ubicado en el Departamento TERCERO ARRIBA, Pedanía PUNTA DEL AGUA,"
                        + " Municipalidad de HERNANDO, calle DORREGO s/n, designado como LOTE 102 de la"
                        + " MANZANA OFICIAL 106 que se describe como sigue: PARCELA de 4 lados que"
                        + " partiendo del vértice A con rumbo este hasta el vértice B mide 20.00m (Lado A-B)"
                        + " colindando con Calle Dorrego;")
                .endsWith(". Formando una SUPERFICIE de 600.00m2.");
    }

    @Test
    void elEncabezadoUrbanoQuedaEnUnaSolaLineaSinEspaciosDeMas() {
        Parcela parcela = rectangulo()
                .conEncabezado(DatosEncabezado.urbano(
                        "TERCERO  ARRIBA", "PUNTA\tDEL AGUA", "HERNANDO\n", "DORREGO  s/n", "106\r\n", "LOTE  102"));

        String texto = generador.generar(parcela);

        assertThat(texto)
                .startsWith("Inmueble ubicado en el Departamento TERCERO ARRIBA, Pedanía PUNTA DEL AGUA,"
                        + " Municipalidad de HERNANDO, calle DORREGO s/n, designado como LOTE 102 de la"
                        + " MANZANA OFICIAL 106 que se describe como sigue: PARCELA de 4 lados que ")
                .doesNotContain("  ", "\n", "\r", "\t");
    }

    @Test
    void redactaElEncabezadoUrbanoConComunaYPermiteOmitirJurisdiccionYManzanaOficial() {
        Parcela conComuna = rectangulo()
                .conEncabezado(DatosEncabezado.urbano(
                        "PUNILLA",
                        "SAN ROQUE",
                        TipoJurisdiccion.COMUNA,
                        "SAN ANTONIO",
                        "DORREGO s/n",
                        "106",
                        "LOTE 102"));
        Parcela sinOpcionales = rectangulo()
                .conEncabezado(DatosEncabezado.urbano(
                        "TERCERO ARRIBA", "PUNTA DEL AGUA", null, "DORREGO s/n", null, "LOTE 102"));

        assertThat(generador.generar(conComuna))
                .startsWith("Inmueble ubicado en el Departamento PUNILLA, Pedanía SAN ROQUE, Comuna de SAN ANTONIO,"
                        + " calle DORREGO s/n, designado como LOTE 102 de la MANZANA OFICIAL 106 que se describe como"
                        + " sigue: PARCELA de 4 lados que ");
        assertThat(generador.generar(sinOpcionales))
                .startsWith("Inmueble ubicado en el Departamento TERCERO ARRIBA, Pedanía PUNTA DEL AGUA, calle"
                        + " DORREGO s/n, designado como LOTE 102 que se describe como sigue: PARCELA de 4 lados que ")
                .doesNotContain("Municipalidad", "Comuna", "MANZANA OFICIAL");
    }

    @Test
    void puedeEscribirLosAngulosEnGradosYMinutos() {
        Parcela base = rectangulo();
        Parcela conSegundos = new Parcela(
                base.encabezado(),
                base.vertices(),
                List.of(
                        Angulo.deGms(89, 59, 45),
                        Angulo.deGms(90, 2, 20),
                        Angulo.deGms(90, 2, 35),
                        Angulo.deGms(89, 55, 20)),
                base.lados(),
                base.superficieCalculada(),
                null);

        String texto =
                generador.generar(conSegundos, new OpcionesDescripcion(true, true, FormatoAngulo.GRADOS_MINUTOS));

        assertThat(texto)
                .contains("; desde el vértice B con rumbo sud y ángulo de 90º02’ hasta el vértice C")
                .contains("; desde el vértice C con rumbo oeste y ángulo de 90º03’ hasta el vértice D")
                .contains("; desde el vértice D con rumbo norte y ángulo de 89º55’ hasta el vértice inicial A")
                .contains("cerrando la figura con un ángulo de 90º00’, mide")
                .doesNotContain("”");
    }

    @Test
    void escribeLasMedidasSiempreConDosDecimales() {
        Parcela calculada = rectangulo();
        List<String> medidas = List.of("200", "100.005", "200.1", "99.99");
        List<Lado> lados = new ArrayList<>();
        for (int i = 0; i < calculada.lados().size(); i++) {
            Lado lado = calculada.lados().get(i);
            lados.add(new Lado(
                    lado.desde(),
                    lado.hasta(),
                    new BigDecimal(medidas.get(i)),
                    Origen.MANUAL,
                    lado.rumbo(),
                    lado.lindero()));
        }
        Parcela parcela = new Parcela(
                calculada.encabezado(),
                calculada.vertices(),
                calculada.angulos(),
                lados,
                calculada.superficieCalculada(),
                null);

        assertThat(generador.generar(parcela))
                .contains("mide 200.00m (Lado A-B)")
                .contains("mide 100.01m (Lado B-C)")
                .contains("mide 200.10m (Lado C-D)")
                .contains("mide 99.99m (Lado D-A)");
    }

    @Test
    void agrupaLosLinderosIgualesDeLadosConsecutivos() {
        String texto = generador.generar(rectangulo("Camino público", "Camino público", "Camino público", "Parcela 7"));

        assertThat(texto)
                .contains("(Lado A-B); desde")
                .contains("(Lado B-C); desde")
                .contains("(Lado C-D) colindando estos tres lados con Camino público; desde")
                .contains("(Lado D-A) colindando con Parcela 7. Formando");
        assertThat(texto.split("Camino público", -1)).hasSize(2);
    }

    @Test
    void noAgrupaDelUltimoLadoAlPrimero() {
        String texto = generador.generar(rectangulo("Ruta 6", "Parcela 1", "Parcela 2", "Ruta 6"));

        assertThat(texto).contains("(Lado A-B) colindando con Ruta 6;").contains("(Lado D-A) colindando con Ruta 6.");
    }

    @Test
    void sinAgruparCadaLadoRepiteSuLindero() {
        String texto = generador.generar(
                rectangulo("Camino público", "Camino público", null, null), new OpcionesDescripcion(true, false));

        assertThat(texto)
                .contains("(Lado A-B) colindando con Camino público;")
                .contains("(Lado B-C) colindando con Camino público;")
                .doesNotContain("estos");
    }

    @Test
    void conRumboSoloEnElPrimerLadoLosDemasSoloLlevanElAngulo() {
        String texto = generador.generar(rectangulo(), new OpcionesDescripcion(false, true));

        assertThat(texto)
                .contains("partiendo del vértice A con rumbo este hasta")
                .contains("; desde el vértice B con ángulo de 90º00’00” hasta el vértice C")
                .doesNotContain("rumbo sud");
    }

    @Test
    void ignoraLinderosVaciosYLimpiaLosEspacios() {
        String texto = generador.generar(rectangulo("  Camino    público ", "   ", "Camino público"));

        assertThat(texto)
                .contains("(Lado A-B) colindando con Camino público;")
                .contains("(Lado B-C); desde")
                .contains("(Lado C-D) colindando con Camino público;")
                .doesNotContain("  ");
    }

    @Test
    void sinEncabezadoNoSePuedeRedactar() {
        Parcela sinEncabezado = new CalculadoraGeometrica()
                .construir(
                        null,
                        List.of(new Vertice("A", 0, 0), new Vertice("B", 0, 10), new Vertice("C", 10, 0)),
                        Arrays.asList(null, null, null),
                        null);

        assertThatThrownBy(() -> generador.generar(sinEncabezado))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("encabezado");
    }

    @ParameterizedTest
    @CsvSource(
            delimiterString = " -> ",
            value = {"2 -> dos", "3 -> tres", "10 -> diez", "11 -> 11", "41 -> 41"})
    void escribeLaCantidadDeLadosEnLetrasHastaDiez(int cantidad, String esperado) {
        assertThat(GeneradorDescripcion.cantidadEnTexto(cantidad)).isEqualTo(esperado);
    }

    @Test
    void permiteAjustarFrasesDeLaPlantillaSinTocarElCodigo() {
        PlantillaDescripcion personalizada = PlantillaDescripcion.desdeMapa(Map.of(
                "encabezado-manzana-oficial", " de la Manzana Oficial N° {manzanaOficial}",
                "lindero-simple", " lindando con {lindero}",
                "cierre-superficie", ". Superficie total: {superficie}."));
        GeneradorDescripcion generadorPersonalizado = new GeneradorDescripcion(personalizada);
        Parcela parcela = rectangulo("Calle Dorrego")
                .conEncabezado(DatosEncabezado.urbano(
                        "TERCERO ARRIBA", "PUNTA DEL AGUA", "HERNANDO", "DORREGO s/n", "106", "LOTE 102"));

        String texto = generadorPersonalizado.generar(parcela);

        assertThat(texto)
                .contains("designado como LOTE 102 de la Manzana Oficial N° 106 que se describe")
                .contains("(Lado A-B) lindando con Calle Dorrego;")
                .endsWith(". Superficie total: 2Has 0.00m2.");
    }
}
