package com.chiaramadera.descriptorparcelas.dominio.deteccion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.dominio.deteccion.DetectorDeLinderosVecinos.Lote;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DetectorDeLinderosVecinosTest {

    private final DetectorDeLinderosVecinos detector = new DetectorDeLinderosVecinos();
    private final CalculadoraGeometrica calculadora = new CalculadoraGeometrica();

    private Parcela rectangulo(double x0, double y0, double x1, double y1) {
        List<Vertice> vertices = List.of(
                new Vertice("A", x0, y1), new Vertice("B", x1, y1), new Vertice("C", x1, y0), new Vertice("D", x0, y0));
        return calculadora.construir(null, vertices, Arrays.asList(null, null, null, null), null);
    }

    @Test
    @DisplayName("CA-2: completa el lindero compartido entre dos lotes vecinos")
    void completaElLinderoCompartidoEntreDosLotes() {
        Parcela lote1 = rectangulo(0, 0, 100, 100);
        Parcela lote2 = rectangulo(100, 0, 200, 100);

        List<Parcela> resultado = detector.completarLinderos(List.of(new Lote(lote1, "1"), new Lote(lote2, "2")));

        assertThat(resultado.get(0).lados().get(1).lindero()).isEqualTo("Lote 2 del mismo plano");
        assertThat(resultado.get(1).lados().get(3).lindero()).isEqualTo("Lote 1 del mismo plano");
        assertThat(resultado.get(0).lados().get(0).lindero()).isNull();
        assertThat(resultado.get(1).lados().get(1).lindero()).isNull();
    }

    @Test
    void detectaVariosVecinosSobreUnMismoLadoEnOrdenGeometrico() {
        // Lote 3 arriba (y: 100..200, x: 0..200) comparte su lado sur (C-D, de derecha a izquierda: x=200 a x=0)
        // primero con Lote 2 (x: 100..200) y luego con Lote 1 (x: 0..100).
        Parcela lote1 = rectangulo(0, 0, 100, 100);
        Parcela lote2 = rectangulo(100, 0, 200, 100);
        Parcela lote3 = rectangulo(0, 100, 200, 200);

        List<Parcela> resultado = detector.completarLinderos(
                List.of(new Lote(lote1, "1"), new Lote(lote2, "2"), new Lote(lote3, "LOTE 3")));

        assertThat(resultado.get(0).lados().get(0).lindero()).isEqualTo("LOTE 3 del mismo plano");
        assertThat(resultado.get(1).lados().get(0).lindero()).isEqualTo("LOTE 3 del mismo plano");
        assertThat(resultado.get(2).lados().get(2).lindero())
                .isEqualTo("en parte con Lote 2 y en parte con Lote 1 del mismo plano");
    }

    @Test
    void usaElNumeroDeOrdenSiElLoteVecinoNoTieneDesignacion() {
        Parcela primero = rectangulo(0, 0, 50, 50);
        Parcela segundo = rectangulo(50, 0, 100, 50);

        List<Parcela> resultado = detector.completarLinderos(List.of(new Lote(primero, null), new Lote(segundo, "  ")));

        assertThat(resultado.get(0).lados().get(1).lindero()).isEqualTo("Lote 2 del mismo plano");
        assertThat(resultado.get(1).lados().get(3).lindero()).isEqualTo("Lote 1 del mismo plano");
    }

    @Test
    void noMarcaComoVecinosLotesQueSoloSeTocanEnUnVertice() {
        Parcela diagonal1 = rectangulo(0, 0, 50, 50);
        Parcela diagonal2 = rectangulo(50, 50, 100, 100);

        List<Parcela> resultado =
                detector.completarLinderos(List.of(new Lote(diagonal1, "1"), new Lote(diagonal2, "2")));

        assertThat(resultado.get(0).lados())
                .allSatisfy(lado -> assertThat(lado.lindero()).isNull());
        assertThat(resultado.get(1).lados())
                .allSatisfy(lado -> assertThat(lado.lindero()).isNull());
    }

    @Test
    void respetaLinderosYaCargadosYNoTocaPlanosDeUnSoloLote() {
        Parcela lote1 = rectangulo(0, 0, 100, 100).conLinderos(Arrays.asList(null, "Camino existente", null, null));
        Parcela lote2 = rectangulo(100, 0, 200, 100);

        List<Parcela> unSoloLote = detector.completarLinderos(List.of(new Lote(lote1, "1")));
        List<Parcela> dosLotes = detector.completarLinderos(List.of(new Lote(lote1, "1"), new Lote(lote2, "2")));

        assertThat(unSoloLote).containsExactly(lote1);
        assertThat(dosLotes.get(0).lados().get(1).lindero()).isEqualTo("Camino existente");
        assertThat(dosLotes.get(1).lados().get(3).lindero()).isEqualTo("Lote 1 del mismo plano");
    }

    @Test
    void rechazaToleranciaNegativa() {
        assertThatThrownBy(() -> new DetectorDeLinderosVecinos(-0.01)).isInstanceOf(IllegalArgumentException.class);
    }
}
