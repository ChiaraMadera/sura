package com.chiaramadera.descriptorparcelas.infraestructura.web.dto;

import com.chiaramadera.descriptorparcelas.aplicacion.ParcelaDetectada;
import com.chiaramadera.descriptorparcelas.dominio.geometria.FormatoSuperficie;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Angulo;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import java.math.BigDecimal;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Una parcela encontrada en el plano, con todo lo que muestra la pantalla de revisión.
 *
 * @param angulos {@code angulos.get(i)} es el ángulo interior en {@code vertices.get(i)}, como se escribe en la
 *     descripción: {@code "90º07’22”"}
 * @param superficieCalculada en m², con 2 decimales
 * @param superficieCalculadaTexto como se escribe en la descripción: {@code "42Has 5475.55m2"}
 * @param superficieDeclarada la escrita en el plano, si había
 */
public record ParcelaDetectadaDto(
        @Nullable String designacion,
        List<VerticeDto> vertices,
        List<LadoDto> lados,
        List<String> angulos,
        BigDecimal superficieCalculada,
        String superficieCalculadaTexto,
        @Nullable BigDecimal superficieDeclarada,
        List<String> avisos,
        List<AlertaValidacionDto> alertas) {

    public static ParcelaDetectadaDto de(ParcelaDetectada detectada) {
        Parcela parcela = detectada.parcela();
        return new ParcelaDetectadaDto(
                detectada.designacion(),
                parcela.vertices().stream().map(VerticeDto::de).toList(),
                parcela.lados().stream().map(LadoDto::de).toList(),
                parcela.angulos().stream().map(Angulo::toString).toList(),
                parcela.superficieCalculada(),
                FormatoSuperficie.formatear(parcela.superficieCalculada()),
                parcela.superficieDeclarada(),
                detectada.avisos(),
                detectada.alertas().stream().map(AlertaValidacionDto::de).toList());
    }
}
