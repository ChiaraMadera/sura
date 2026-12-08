package com.chiaramadera.descriptorparcelas.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorDePlano;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Segmento;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Lado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Rumbo;
import com.chiaramadera.descriptorparcelas.dominio.validacion.AlertaValidacion;
import com.chiaramadera.descriptorparcelas.dominio.validacion.Severidad;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class AnalizarPlanoTest {

    private static final InputStream ARCHIVO = new ByteArrayInputStream(new byte[0]);

    @Test
    void calculaMedidasRumbosAngulosYSuperficieDeCadaParcela() {
        Dibujo cuadrado = new Plano()
                .cuadrado(0, 0, 100)
                .texto("Sup. 1Ha 0000.00m2", 50, 50)
                .texto("1234-5678", 50, 40)
                .dibujo();

        AnalisisDePlano analisis =
                new AnalizarPlano(List.of(new LectorFijo(".dxf", cuadrado))).analizar("plano.dxf", ARCHIVO);

        assertThat(analisis.parcelas()).hasSize(1);
        ParcelaDetectada detectada = analisis.parcelas().getFirst();
        Parcela parcela = detectada.parcela();
        assertThat(parcela.lados()).extracting(Lado::nombre).containsExactly("A-B", "B-C", "C-D", "D-A");
        assertThat(parcela.lados())
                .extracting(Lado::rumbo)
                .containsExactly(Rumbo.ESTE, Rumbo.SUD, Rumbo.OESTE, Rumbo.NORTE);
        assertThat(parcela.lados())
                .extracting(lado -> lado.medida().toPlainString())
                .containsOnly("100.00");
        assertThat(parcela.lados()).extracting(Lado::lindero).containsOnly((String) null);
        assertThat(parcela.angulos()).containsOnly(Angulo.deGms(90, 0, 0));
        assertThat(parcela.superficieCalculada()).isEqualByComparingTo("10000");
        assertThat(parcela.superficieDeclarada()).isEqualByComparingTo("10000");
        assertThat(detectada.designacion()).isEqualTo("1234-5678");
        assertThat(analisis.avisos()).isEmpty();
    }

    @Test
    void usaElLectorQueSoportaElArchivo() {
        Dibujo vacio = new Plano().dibujo();
        Dibujo cuadrado = new Plano().cuadrado(0, 0, 100).dibujo();
        AnalizarPlano analizar =
                new AnalizarPlano(List.of(new LectorFijo(".pdf", vacio), new LectorFijo(".dxf", cuadrado)));

        assertThat(analizar.analizar("PLANO.DXF", ARCHIVO).encontroAlguna()).isTrue();
        assertThat(analizar.analizar("plano.pdf", ARCHIVO).encontroAlguna()).isFalse();
    }

    @Test
    void rechazaUnFormatoQueNingunLectorEntiende() {
        AnalizarPlano analizar = new AnalizarPlano(List.of(new LectorFijo(".dxf", new Plano().dibujo())));

        assertThatThrownBy(() -> analizar.analizar("plano.dwg", ARCHIVO))
                .isInstanceOf(FormatoNoSoportadoException.class)
                .hasMessageContaining("plano.dwg");
    }

    @Test
    void juntaLosAvisosDeLaLecturaYDeLaDeteccion() {
        Dibujo sinParcelas = new Plano().aviso("Se ignoró una entidad SPLINE").dibujo();

        AnalisisDePlano analisis =
                new AnalizarPlano(List.of(new LectorFijo(".dxf", sinParcelas))).analizar("plano.dxf", ARCHIVO);

        assertThat(analisis.encontroAlguna()).isFalse();
        assertThat(analisis.avisos())
                .containsExactly(
                        "Se ignoró una entidad SPLINE",
                        "No se encontró ningún polígono cerrado con nombres de vértice en sus esquinas.");
    }

    @Test
    void pasaLosAvisosDeCadaParcela() {
        Dibujo conHueco = new Plano()
                .linea(0, 100, 100, 100)
                .linea(100.3, 100, 100, 0)
                .linea(100, 0, 0, 0)
                .linea(0, 0, 0, 100)
                .nombresDelCuadrado(0, 0, 100)
                .dibujo();

        AnalisisDePlano analisis =
                new AnalizarPlano(List.of(new LectorFijo(".dxf", conHueco))).analizar("plano.dxf", ARCHIVO);

        assertThat(analisis.parcelas().getFirst().avisos())
                .containsExactly("Se cerró un hueco de 0.30 m entre dos líneas del lado B-C.");
    }

    @Test
    void descartaConUnAvisoUnPoligonoConNombresRepetidosYSigueConLosDemas() {
        Dibujo dibujo = new Plano()
                .cuadrado(0, 0, 100)
                .poligono(300, 0, 300, 100, 400, 100, 400, 0)
                .etiqueta("E", 298, -2)
                .etiqueta("F", 298, 102)
                .etiqueta("E", 402, 102)
                .etiqueta("G", 402, -2)
                .dibujo();

        AnalisisDePlano analisis =
                new AnalizarPlano(List.of(new LectorFijo(".dxf", dibujo))).analizar("plano.dxf", ARCHIVO);

        assertThat(analisis.parcelas()).hasSize(1);
        assertThat(analisis.avisos()).hasSize(1);
        assertThat(analisis.avisos().getFirst()).startsWith("Se descartó el polígono E-F-E-G:");
    }

    @Test
    void validaLaSuperficieDeclaradaAlAnalizarElPlano() {
        Dibujo conDiferencia = new Plano()
                .cuadrado(0, 0, 100)
                .texto("Sup. 1Ha 0025.00m2", 50, 50)
                .dibujo();

        AnalisisDePlano analisis =
                new AnalizarPlano(List.of(new LectorFijo(".dxf", conDiferencia))).analizar("plano.dxf", ARCHIVO);

        assertThat(analisis.parcelas()).hasSize(1);
        assertThat(analisis.parcelas().getFirst().alertas()).singleElement().satisfies((AlertaValidacion alerta) -> {
            assertThat(alerta.codigo()).isEqualTo("V-02");
            assertThat(alerta.severidad()).isEqualTo(Severidad.ERROR);
            assertThat(alerta.mensaje()).contains("25.00 m²");
        });
    }

    @Test
    void completaAutomaticamenteElLinderoEntreLotesVecinosDelMismoPlano() {
        Dibujo dosLotes = new Plano()
                .poligono(0, 0, 0, 100, 100, 100, 100, 0)
                .poligono(100, 0, 100, 100, 200, 100, 200, 0)
                .etiqueta("A", -2, 102)
                .etiqueta("B", 100, 102)
                .etiqueta("C", 100, -2)
                .etiqueta("D", -2, -2)
                .etiqueta("E", 202, 102)
                .etiqueta("F", 202, -2)
                .texto("1001-0001", 50, 50)
                .texto("1001-0002", 150, 50)
                .dibujo();

        AnalisisDePlano analisis =
                new AnalizarPlano(List.of(new LectorFijo(".dxf", dosLotes))).analizar("subdivision.dxf", ARCHIVO);

        assertThat(analisis.parcelas()).hasSize(2);
        List<String> linderosCompletados = analisis.parcelas().stream()
                .flatMap(p -> p.parcela().lados().stream())
                .map(Lado::lindero)
                .filter(l -> l != null)
                .toList();
        assertThat(linderosCompletados)
                .containsExactlyInAnyOrder("Lote 1001-0002 del mismo plano", "Lote 1001-0001 del mismo plano");
    }

    @Test
    void necesitaAlMenosUnLector() {
        assertThatThrownBy(() -> new AnalizarPlano(List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    /** Lector de prueba: soporta una extensión y siempre devuelve el mismo dibujo. */
    private record LectorFijo(String extension, Dibujo dibujo) implements LectorDePlano {

        @Override
        public boolean soporta(String nombreArchivo) {
            return nombreArchivo.toLowerCase(Locale.ROOT).endsWith(extension);
        }

        @Override
        public Dibujo leer(InputStream archivo) {
            return dibujo;
        }
    }

    /** Arma dibujos de prueba; los textos tienen 1 m de altura. */
    private static final class Plano {

        private final List<Segmento> segmentos = new ArrayList<>();
        private final List<Texto> textos = new ArrayList<>();
        private final List<String> avisos = new ArrayList<>();

        Plano linea(double x1, double y1, double x2, double y2) {
            segmentos.add(new Segmento(new Punto(x1, y1), new Punto(x2, y2), "LIMITE"));
            return this;
        }

        Plano poligono(double... coordenadas) {
            int puntos = coordenadas.length / 2;
            for (int i = 0; i < puntos; i++) {
                int j = (i + 1) % puntos;
                linea(coordenadas[2 * i], coordenadas[2 * i + 1], coordenadas[2 * j], coordenadas[2 * j + 1]);
            }
            return this;
        }

        /** Cuadrado con A arriba a la izquierda y el resto en sentido horario. */
        Plano cuadrado(double x, double y, double lado) {
            return poligono(x, y, x + lado, y, x + lado, y + lado, x, y + lado).nombresDelCuadrado(x, y, lado);
        }

        Plano nombresDelCuadrado(double x, double y, double lado) {
            return etiqueta("A", x - 2, y + lado + 2)
                    .etiqueta("B", x + lado + 2, y + lado + 2)
                    .etiqueta("C", x + lado + 2, y - 2)
                    .etiqueta("D", x - 2, y - 2);
        }

        Plano etiqueta(String nombre, double x, double y) {
            return texto(nombre, x, y);
        }

        Plano texto(String contenido, double x, double y) {
            textos.add(new Texto(contenido, new Punto(x, y), 1, "TEXTO"));
            return this;
        }

        Plano aviso(String aviso) {
            avisos.add(aviso);
            return this;
        }

        Dibujo dibujo() {
            return new Dibujo(segmentos, textos, List.of(), avisos);
        }
    }
}
