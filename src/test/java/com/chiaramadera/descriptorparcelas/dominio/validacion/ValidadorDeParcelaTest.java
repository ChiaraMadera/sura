package com.chiaramadera.descriptorparcelas.dominio.validacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ValidadorDeParcelaTest {

    private final ValidadorDeParcela validador = new ValidadorDeParcela();
    private final CalculadoraGeometrica calculadora = new CalculadoraGeometrica();

    private Parcela rectangulo(BigDecimal superficieDeclarada, String... linderos) {
        List<Vertice> vertices = List.of(
                new Vertice("A", 0, 100), new Vertice("B", 200, 100), new Vertice("C", 200, 0), new Vertice("D", 0, 0));
        return calculadora.construir(null, vertices, Arrays.asList(linderos), superficieDeclarada);
    }

    @Test
    void unaParcelaCorrectaConTodosLosLinderosNoTieneAlertas() {
        Parcela parcela = rectangulo(new BigDecimal("20000.00"), "Norte", "Este", "Sud", "Oeste");

        assertThat(validador.validar(parcela)).isEmpty();
    }

    @Test
    @DisplayName("CA-1: detecta un error de cierre angular cuando supera la tolerancia")
    void detectaErrorDeCierreAngular() {
        Parcela base = rectangulo(null, "N", "E", "S", "O");
        Parcela conError = new Parcela(
                base.encabezado(),
                base.vertices(),
                List.of(
                        Angulo.parse("90º02’20”"),
                        Angulo.parse("89º56’10”"),
                        Angulo.parse("89º59’25”"),
                        Angulo.parse("89º59’15”")),
                base.lados(),
                base.superficieCalculada(),
                null);

        List<AlertaValidacion> alertas = validador.validarGeometria(conError);

        assertThat(alertas).hasSize(1);
        assertThat(alertas.getFirst().codigo()).isEqualTo("V-01");
        assertThat(alertas.getFirst().esError()).isTrue();
        assertThat(alertas.getFirst().mensaje())
                .contains("359º57’10”")
                .contains("360º00’00”")
                .contains("0º02’50”");
    }

    @Test
    @DisplayName("CA-2: tolera diferencias de cierre angular hasta 5 segundos por redondeo")
    void toleraDiferenciaDeCierreAngularHastaCincoSegundos() {
        Parcela base = rectangulo(null, "N", "E", "S", "O");
        Parcela dentroDeTolerancia = new Parcela(
                base.encabezado(),
                base.vertices(),
                List.of(
                        Angulo.deGms(90, 0, 0),
                        Angulo.deGms(90, 0, 0),
                        Angulo.deGms(90, 0, 0),
                        Angulo.deGms(89, 59, 55)),
                base.lados(),
                base.superficieCalculada(),
                null);

        assertThat(validador.validarGeometria(dentroDeTolerancia)).isEmpty();
    }

    @Test
    @DisplayName("CA-3: detecta diferencia de superficie mayor a la tolerancia y muestra ambas")
    void detectaDiferenciaDeSuperficie() {
        Parcela parcela = rectangulo(new BigDecimal("20005.50"), "N", "E", "S", "O");

        List<AlertaValidacion> alertas = validador.validarGeometria(parcela);

        assertThat(alertas).hasSize(1);
        assertThat(alertas.getFirst().codigo()).isEqualTo("V-02");
        assertThat(alertas.getFirst().esError()).isTrue();
        assertThat(alertas.getFirst().mensaje())
                .contains("2Has 0.00m2")
                .contains("2Has 5.50m2")
                .contains("5.50 m²");
    }

    @Test
    void toleraDiferenciaDeSuperficieDentroDeUnMetroCuadrado() {
        Parcela parcela = rectangulo(new BigDecimal("20001.00"), "N", "E", "S", "O");

        assertThat(validador.validarGeometria(parcela)).isEmpty();
    }

    @Test
    @DisplayName("CA-4: detecta un polígono que se cruza a sí mismo")
    void detectaPoligonoAutoIntersecado() {
        List<Vertice> moño = List.of(
                new Vertice("A", 0, 0), new Vertice("B", 10, 10), new Vertice("C", 10, 0), new Vertice("D", 0, 10));
        Parcela parcela = calculadora.construir(null, moño, Arrays.asList("1", "2", "3", "4"), null);

        List<AlertaValidacion> alertas = validador.validarGeometria(parcela);

        assertThat(alertas).anySatisfy(alerta -> {
            assertThat(alerta.codigo()).isEqualTo("V-08");
            assertThat(alerta.esError()).isTrue();
            assertThat(alerta.mensaje()).contains("A-B").contains("C-D");
        });
    }

    @Test
    @DisplayName("CA-5: advierte si faltan linderos solo en la validación completa")
    void advierteLinderosFaltantes() {
        Parcela conUnoFaltante = rectangulo(null, "Norte", "Este", "Sud", null);
        Parcela conVariosFaltantes = rectangulo(null, "Norte", null, " ", null);

        assertThat(validador.validarGeometria(conVariosFaltantes)).isEmpty();
        assertThat(validador.validar(conUnoFaltante)).singleElement().satisfies(alerta -> {
            assertThat(alerta.codigo()).isEqualTo("V-07");
            assertThat(alerta.severidad()).isEqualTo(Severidad.ADVERTENCIA);
            assertThat(alerta.mensaje()).contains("Un lado no tiene lindero");
        });
        assertThat(validador.validar(conVariosFaltantes)).singleElement().satisfies(alerta -> {
            assertThat(alerta.codigo()).isEqualTo("V-07");
            assertThat(alerta.severidad()).isEqualTo(Severidad.ADVERTENCIA);
            assertThat(alerta.mensaje()).contains("3 lados no tienen lindero");
        });
    }

    @Test
    void rechazaToleranciasYAlertasInvalidas() {
        assertThatThrownBy(() -> new ToleranciasValidacion(-1, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ToleranciasValidacion(5, new BigDecimal("-0.01")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AlertaValidacion(" ", Severidad.ERROR, "mensaje"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AlertaValidacion("V-01", Severidad.ERROR, ""))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
