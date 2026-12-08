package com.chiaramadera.descriptorparcelas.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class AnguloTest {

    @Test
    @DisplayName("CA-1: parsea el formato de la oficina y lo vuelve a escribir igual")
    void parseaYFormateaElFormatoDeLaOficina() {
        Angulo angulo = Angulo.parse("90º02’20”");

        assertThat(angulo.totalSegundos()).isEqualTo(324140);
        assertThat(angulo).hasToString("90º02’20”");
    }

    @ParameterizedTest
    @DisplayName("CA-2: acepta las variantes de símbolos que aparecen en planos y descripciones")
    @ValueSource(
            strings = {
                "89°59'25\"", // símbolos de teclado
                "89º59’25”", // símbolos tipográficos
                "89º59’25", // sin marca de segundos
                "89º59’25’", // con comilla simple al final
                "89 59 25", // separado por espacios
                " 89° 59' 25\" " // con espacios alrededor
            })
    void aceptaVariantesDeSimbolos(String texto) {
        assertThat(Angulo.parse(texto)).isEqualTo(Angulo.deGms(89, 59, 25));
    }

    @Test
    @DisplayName("CA-3: sumar ángulos no acumula error de redondeo")
    void sumaAngulos() {
        List<Angulo> angulos = List.of(
                Angulo.parse("90º02’20”"),
                Angulo.parse("89º56’10”"),
                Angulo.parse("89º59’25”"),
                Angulo.parse("89º59’15”"));

        Angulo suma = angulos.stream().reduce(new Angulo(0), Angulo::mas);

        assertThat(suma).hasToString("359º57’10”");
    }

    @Test
    @DisplayName("CA-4: convierte grados decimales redondeando al segundo")
    void convierteGradosDecimales() {
        assertThat(Angulo.deGrados(90.00611)).hasToString("90º00’22”");
    }

    @Test
    @DisplayName("CA-5: minutos y segundos siempre con 2 dígitos")
    void formateaConDosDigitos() {
        assertThat(Angulo.deGms(5, 3, 7)).hasToString("5º03’07”");
    }

    @Test
    void admiteAngulosMayoresA180() {
        Angulo concavo = Angulo.parse("269º58’02”");

        assertThat(concavo.grados()).isEqualTo(269);
        assertThat(concavo.minutos()).isEqualTo(58);
        assertThat(concavo.segundos()).isEqualTo(2);
    }

    @Test
    void restaYCompara() {
        Angulo esperado = Angulo.deGms(360, 0, 0);
        Angulo suma = Angulo.parse("359º57’10”");

        Angulo diferencia = esperado.menos(suma);

        assertThat(diferencia).hasToString("0º02’50”");
        assertThat(suma).isLessThan(esperado);
        assertThat(suma.menos(esperado)).hasToString("-0º02’50”");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "noventa grados", "90º", "90º61’00”", "90º00’75”"})
    void rechazaTextosInvalidos(String texto) {
        assertThatThrownBy(() -> Angulo.parse(texto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageStartingWith("Ángulo inválido");
    }

    @Test
    void escribeDigitosOccidentalesAunqueElSistemaEsteEnOtroIdioma() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"));

            assertThat(Angulo.deGms(90, 2, 20)).hasToString("90º02’20”");
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void rechazaNull() {
        assertThatThrownBy(() -> Angulo.parse(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @Timeout(value = 2, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    @DisplayName("S5852: un texto con muchos espacios se resuelve enseguida, sin retroceder")
    void muchosEspaciosNoTrabanLaLectura() {
        String espacios = " ".repeat(50_000);
        String valido = espacios + "90" + espacios + "02" + espacios + "20" + espacios;
        String invalido = "90" + espacios + "02" + espacios + "x";

        assertThat(Angulo.parse(valido)).hasToString("90º02’20”");
        assertThatThrownBy(() -> Angulo.parse(invalido)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(
            delimiterString = " -> ",
            value = {
                "90º00’00” -> 90º00’",
                "90º02’29” -> 90º02’",
                "90º02’30” -> 90º03’",
                "89º59’29” -> 89º59’",
                "89º59’30” -> 90º00’",
                "269º59’45” -> 270º00’",
                "5º03’07” -> 5º03’"
            })
    void formateaEnGradosYMinutosRedondeandoAlMinutoMasCercano(String gms, String esperado) {
        Angulo angulo = Angulo.parse(gms);

        assertThat(angulo.enGradosYMinutos()).isEqualTo(esperado);
    }

    @Test
    void enGradosYMinutosNoEscribeCeroNegativo() {
        assertThat(new Angulo(-10).enGradosYMinutos()).isEqualTo("0º00’");
        assertThat(new Angulo(-30).enGradosYMinutos()).isEqualTo("-0º01’");
    }
}
