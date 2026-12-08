package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.chiaramadera.descriptorparcelas.aplicacion.ParcelaEditada;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.FormatoAngulo;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.modelo.DatosEncabezado;
import com.chiaramadera.descriptorparcelas.dominio.modelo.TipoJurisdiccion;
import com.chiaramadera.descriptorparcelas.dominio.modelo.TipoLote;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Vertice;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConversionesDtoTest {

    private static final EncabezadoDto ENCABEZADO = new EncabezadoDto("CORDOBA", "TEST", "  ", "LOTE 1-1");
    private static final List<VerticeDto> VERTICES =
            List.of(new VerticeDto("A", 0.0, 10.0), new VerticeDto("B", 10.0, 10.0), new VerticeDto("C", 10.0, 0.0));

    @Test
    void lasOpcionesOmitidasTomanElValorPorDefecto() {
        assertThat(OpcionesDto.aOpciones(null)).isEqualTo(OpcionesDescripcion.POR_DEFECTO);
        assertThat(OpcionesDto.aOpciones(new OpcionesDto(null, null, null))).isEqualTo(OpcionesDescripcion.POR_DEFECTO);
        assertThat(OpcionesDto.aOpciones(new OpcionesDto(false, null))).isEqualTo(new OpcionesDescripcion(false, true));
        assertThat(OpcionesDto.aOpciones(new OpcionesDto(null, false))).isEqualTo(new OpcionesDescripcion(true, false));
        assertThat(OpcionesDto.aOpciones(new OpcionesDto(null, null, FormatoAngulo.GRADOS_MINUTOS)))
                .isEqualTo(new OpcionesDescripcion(true, true, FormatoAngulo.GRADOS_MINUTOS));
    }

    @Test
    void convierteLaParcelaRevisadaSinLinderosNiVerticeInicial() {
        ParcelaEditada editada = new ParcelaEntradaDto(ENCABEZADO, VERTICES, null, "  ", null).aParcelaEditada();

        assertThat(editada.vertices())
                .containsExactly(new Vertice("A", 0, 10), new Vertice("B", 10, 10), new Vertice("C", 10, 0));
        assertThat(editada.linderos()).isEmpty();
        assertThat(editada.verticeInicial()).isNull();
        assertThat(editada.encabezado().lugar()).isNull();
        assertThat(editada.encabezado().designacion()).isEqualTo("LOTE 1-1");
    }

    @Test
    void conservaLosLinderosYElVerticeInicial() {
        ParcelaEditada editada = new ParcelaEntradaDto(
                        ENCABEZADO, VERTICES, List.of("Camino", "Ruta", "Parcela 7"), " B ", null)
                .aParcelaEditada();

        assertThat(editada.linderos()).containsExactly("Camino", "Ruta", "Parcela 7");
        assertThat(editada.verticeInicial()).isEqualTo("B");
    }

    @Test
    void convierteUnEncabezadoUrbanoYAsumeRuralSiNoVieneTipoLote() {
        EncabezadoDto urbanoDto = new EncabezadoDto(
                TipoLote.URBANO,
                "TERCERO ARRIBA",
                "PUNTA DEL AGUA",
                null,
                TipoJurisdiccion.COMUNA,
                "SAN ANTONIO",
                "DORREGO s/n",
                null,
                "LOTE 102");
        EncabezadoDto sinTipoDto =
                new EncabezadoDto(null, "CORDOBA", "TEST", "PARAJE", null, null, null, null, "LOTE 1");

        DatosEncabezado urbano = urbanoDto.aDatos();
        DatosEncabezado sinTipo = sinTipoDto.aDatos();

        assertThat(urbano.esUrbano()).isTrue();
        assertThat(urbano.tipoJurisdiccion()).isEqualTo(TipoJurisdiccion.COMUNA);
        assertThat(urbano.jurisdiccion()).isEqualTo("SAN ANTONIO");
        assertThat(urbano.calle()).isEqualTo("DORREGO s/n");
        assertThat(urbano.manzanaOficial()).isNull();
        assertThat(sinTipo.esUrbano()).isFalse();
        assertThat(sinTipo.lugar()).isEqualTo("PARAJE");
    }
}
