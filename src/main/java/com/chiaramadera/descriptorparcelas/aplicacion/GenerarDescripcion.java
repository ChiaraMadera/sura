package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.DescripcionLote;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.GeneradorDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.OpcionesDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import java.util.List;
import java.util.Objects;

/**
 * Caso de uso "ver la descripción" (HU-07 y HU-10): recalcula una o varias parcelas que revisó la secretaria y redacta
 * sus descripciones.
 */
public final class GenerarDescripcion {

    private final ArmadorDeParcelas armador;
    private final GeneradorDescripcion generador;

    public GenerarDescripcion() {
        this(new CalculadoraGeometrica(), new GeneradorDescripcion());
    }

    public GenerarDescripcion(CalculadoraGeometrica calculadora, GeneradorDescripcion generador) {
        this.armador = new ArmadorDeParcelas(calculadora);
        this.generador = Objects.requireNonNull(generador);
    }

    /** @throws IllegalArgumentException si los datos no forman una parcela válida */
    public String generar(ParcelaEditada parcela, OpcionesDescripcion opciones) {
        return generador.generar(armador.armar(parcela), opciones);
    }

    /**
     * Redacta una descripción por cada lote en el orden recibido (HU-10).
     *
     * @throws IllegalArgumentException si no hay lotes o alguno no forma una parcela válida
     */
    public List<DescripcionLote> generarVarias(List<ParcelaEditada> parcelas, OpcionesDescripcion opciones) {
        if (parcelas.isEmpty()) {
            throw new IllegalArgumentException("No hay ninguna parcela para describir");
        }
        return parcelas.stream()
                .map(parcela -> new DescripcionLote(
                        parcela.encabezado().designacion(), generador.generar(armador.armar(parcela), opciones)))
                .toList();
    }
}
