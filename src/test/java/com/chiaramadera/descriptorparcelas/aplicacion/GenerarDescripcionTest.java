package com.chiaramadera.descriptorparcelas.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GenerarDescripcionTest {

    private static final DatosEncabezado ENCABEZADO = new DatosEncabezado("CORDOBA", "TEST", null, "LOTE 1-1");
    private static final List<Vertice> RECTANGULO = List.of(
            new Vertice("A", 0, 100), new Vertice("B", 200, 100), new Vertice("C", 200, 0), new Vertice("D", 0, 0));

    private final GenerarDescripcion generar = new GenerarDescripcion();

    @Test
    void recalculaLaParcelaYRedactaLaDescripcion() {
        ParcelaEditada parcela = new ParcelaEditada(ENCABEZADO, RECTANGULO, List.of(), null, null);

        String texto = generar.generar(parcela, OpcionesDescripcion.POR_DEFECTO);

        assertThat(texto)
                .startsWith("Inmueble ubicado en el Departamento CORDOBA, Pedanía TEST, que se designa como LOTE 1-1,")
                .contains("partiendo del vértice A con rumbo este hasta el vértice B mide 200.00m (Lado A-B)")
                .contains("Formando una SUPERFICIE de 2Has 0.00m2.");
    }

    @Test
    void empiezaPorElVerticeElegidoYConservaLosLinderosDeCadaLado() {
        List<String> linderos = new ArrayList<>(List.of("Camino público"));
        linderos.add(null);
        linderos.add(null);
        linderos.add("Parcela 7");
        ParcelaEditada parcela = new ParcelaEditada(ENCABEZADO, RECTANGULO, linderos, "C", new BigDecimal("20000"));

        String texto = generar.generar(parcela, OpcionesDescripcion.POR_DEFECTO);

        assertThat(texto)
                .contains("partiendo del vértice C con rumbo oeste hasta el vértice D")
                .contains("(Lado D-A) colindando con Parcela 7;")
                .contains("(Lado A-B) colindando con Camino público;")
                .contains("hasta el vértice inicial C, cerrando la figura");
    }

    @Test
    void rechazaUnaCantidadDeLinderosQueNoCoincideConLaDeLados() {
        ParcelaEditada parcela = new ParcelaEditada(ENCABEZADO, RECTANGULO, List.of("Camino público"), null, null);

        assertThatThrownBy(() -> generar.generar(parcela, OpcionesDescripcion.POR_DEFECTO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaUnVerticeInicialQueNoExiste() {
        ParcelaEditada parcela = new ParcelaEditada(ENCABEZADO, RECTANGULO, List.of(), "Z", null);

        assertThatThrownBy(() -> generar.generar(parcela, OpcionesDescripcion.POR_DEFECTO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("\"Z\"");
    }

    @Test
    void lasListasDeLaParcelaEditadaNoSePuedenModificarDesdeAfuera() {
        List<String> linderos = new ArrayList<>(List.of("Camino público", "", "", ""));
        ParcelaEditada parcela = new ParcelaEditada(ENCABEZADO, RECTANGULO, linderos, null, null);

        linderos.set(0, "Otro");

        assertThat(parcela.linderos().getFirst()).isEqualTo("Camino público");
        assertThatThrownBy(() -> parcela.linderos().set(0, "Otro")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void generaVariasDescripcionesEnOrdenYRechazaListaVacia() {
        ParcelaEditada lote1 = new ParcelaEditada(ENCABEZADO, RECTANGULO, List.of(), null, null);
        ParcelaEditada lote2 = new ParcelaEditada(
                new DatosEncabezado("CORDOBA", "TEST", null, "LOTE 1-2"), RECTANGULO, List.of(), null, null);

        List<DescripcionLote> descripciones =
                generar.generarVarias(List.of(lote1, lote2), OpcionesDescripcion.POR_DEFECTO);

        assertThat(descripciones).extracting(DescripcionLote::titulo).containsExactly("LOTE 1-1", "LOTE 1-2");
        assertThat(descripciones.get(1).texto()).contains("que se designa como LOTE 1-2,");
        assertThatThrownBy(() -> generar.generarVarias(List.of(), OpcionesDescripcion.POR_DEFECTO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
