package com.chiaramadera.descriptorparcelas.dominio.validacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class ValidadorDeCotasDelPlanoTest {

    private final ValidadorDeCotasDelPlano validador = new ValidadorDeCotasDelPlano();
    private final CalculadoraGeometrica calculadora = new CalculadoraGeometrica();

    private Parcela rectangulo() {
        List<Vertice> vertices = List.of(
                new Vertice("A", 0, 100), new Vertice("B", 200, 100), new Vertice("C", 200, 0), new Vertice("D", 0, 0));
        return calculadora.construir(null, vertices, Arrays.asList(null, null, null, null), null);
    }

    private static Texto texto(String contenido, double x, double y) {
        return new Texto(contenido, new Punto(x, y), 2.0, "0");
    }

    @Test
    @DisplayName("V-03: no advierte cuando las medidas escritas coinciden dentro de 0.01 m")
    void noAdvierteSiMedidasCoincidenDentroDeTolerancia() {
        Dibujo dibujo = new Dibujo(
                List.of(),
                List.of(texto("A-B=200.01", 100, 102), texto("B-C = 100,00 m", 202, 50), texto("D-C=199.99", 100, -2)),
                List.of(),
                List.of());

        assertThat(validador.validar(rectangulo(), dibujo)).isEmpty();
    }

    @Test
    @DisplayName("V-03: advierte cuando una medida escrita difiere más de 0.01 m")
    void advierteDiferenciaEnMedidaEscrita() {
        Dibujo dibujo = new Dibujo(List.of(), List.of(texto("A-B=200.45", 100, 102)), List.of(), List.of());

        List<AlertaValidacion> alertas = validador.validar(rectangulo(), dibujo);

        assertThat(alertas).singleElement().satisfies(alerta -> {
            assertThat(alerta.codigo()).isEqualTo("V-03");
            assertThat(alerta.severidad()).isEqualTo(Severidad.ADVERTENCIA);
            assertThat(alerta.mensaje())
                    .contains("A-B")
                    .contains("200.45m")
                    .contains("200.00m")
                    .contains("0.45m");
        });
    }

    @Test
    void ignoraMedidasDeOtroLoteAlejado() {
        Dibujo dibujo = new Dibujo(List.of(), List.of(texto("A-B=999.00", 800, 800)), List.of(), List.of());

        assertThat(validador.validar(rectangulo(), dibujo)).isEmpty();
    }

    @Test
    @DisplayName("V-04: no advierte cuando los ángulos escritos coinciden dentro de 2 segundos")
    void noAdvierteSiAngulosCoincidenDentroDeTolerancia() {
        Dibujo dibujo = new Dibujo(
                List.of(),
                List.of(texto("90°00'02\"", 5, 95), texto("90º00'", 195, 95), texto("89°59'58\"", 195, 5)),
                List.of(),
                List.of());

        assertThat(validador.validar(rectangulo(), dibujo)).isEmpty();
    }

    @Test
    @DisplayName("V-04: advierte cuando un ángulo escrito difiere más de 2 segundos")
    void advierteDiferenciaEnAnguloEscrito() {
        Dibujo dibujo = new Dibujo(
                List.of(), List.of(texto("90°05'10\"", 5, 95), texto("89º50'", 195, 95)), List.of(), List.of());

        List<AlertaValidacion> alertas = validador.validar(rectangulo(), dibujo);

        assertThat(alertas).hasSize(2);
        assertThat(alertas.get(0).codigo()).isEqualTo("V-04");
        assertThat(alertas.get(0).severidad()).isEqualTo(Severidad.ADVERTENCIA);
        assertThat(alertas.get(0).mensaje())
                .contains("vértice A")
                .contains("90º05’10”")
                .contains("90º00’00”");
        assertThat(alertas.get(1).mensaje())
                .contains("vértice B")
                .contains("89º50’")
                .contains("90º00’");
    }

    @Test
    void ignoraAngulosFueraDelPoligono() {
        Dibujo dibujo = new Dibujo(List.of(), List.of(texto("45°00'00\"", -5, 105)), List.of(), List.of());

        assertThat(validador.validar(rectangulo(), dibujo)).isEmpty();
    }

    @Test
    void rechazaToleranciasNegativasParaCotas() {
        assertThatThrownBy(() -> new ToleranciasValidacion(5, BigDecimal.ONE, new BigDecimal("-0.01"), 2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ToleranciasValidacion(5, BigDecimal.ONE, new BigDecimal("0.01"), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @Timeout(value = 2, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void textosLargosNoTrabanLaLecturaDeCotas() {
        String ruido = " ".repeat(50_000);
        Dibujo dibujo = new Dibujo(
                List.of(),
                List.of(
                        texto("A-B=" + "1..".repeat(20_000), 100, 102),
                        texto(ruido + "90°" + ruido + "00'" + ruido + "x", 5, 95)),
                List.of(),
                List.of());

        assertThat(validador.validar(rectangulo(), dibujo)).isEmpty();
    }
}
