package com.chiaramadera.descriptorparcelas.infraestructura.configuracion;

import com.chiaramadera.descriptorparcelas.aplicacion.AnalizarPlano;
import com.chiaramadera.descriptorparcelas.aplicacion.ExportarDescripcion;
import com.chiaramadera.descriptorparcelas.aplicacion.GenerarDescripcion;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.ExportadorDeDescripcion;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorDePlano;
import com.chiaramadera.descriptorparcelas.dominio.descripcion.GeneradorDescripcion;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.infraestructura.docx.ExportadorDocx;
import com.chiaramadera.descriptorparcelas.infraestructura.dwg.ConversorOda;
import com.chiaramadera.descriptorparcelas.infraestructura.dwg.LectorDePlanoDwg;
import com.chiaramadera.descriptorparcelas.infraestructura.dwg.UbicacionOda;
import com.chiaramadera.descriptorparcelas.infraestructura.dxf.LectorDePlanoDxf;
import java.lang.System.Logger.Level;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Crea los casos de uso y los adaptadores como beans de Spring. Así la capa de aplicación no depende de Spring
 * (ADR-0006): sus clases son Java común y se conectan acá.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PropiedadesDePlantilla.class)
public class ConfiguracionDeCasosDeUso {

    private static final System.Logger LOG = System.getLogger(ConfiguracionDeCasosDeUso.class.getName());

    @Bean
    LectorDePlanoDxf lectorDePlanoDxf() {
        return new LectorDePlanoDxf();
    }

    /**
     * Lector de DWG. Si el ODA File Converter no está instalado, el lector igual se registra: así, al subir un DWG, el
     * mensaje explica qué instalar en vez de decir que el formato no se acepta.
     *
     * @param ejecutable ruta del ODAFileConverter; vacía para buscarlo donde se instala normalmente
     * @param prefijo comando que se antepone al conversor (en Linux sin pantalla: {@code xvfb-run -a})
     */
    @Bean
    LectorDePlanoDwg lectorDePlanoDwg(
            @Value("${descriptor.oda.ejecutable:}") String ejecutable,
            @Value("${descriptor.oda.prefijo:}") String prefijo) {
        List<String> partesDelPrefijo =
                prefijo.isBlank() ? List.of() : List.of(prefijo.strip().split("\\s+"));
        ConversorOda conversor =
                new ConversorOda(UbicacionOda.resolver(ejecutable), partesDelPrefijo, ConversorOda.ESPERA_POR_DEFECTO);
        if (conversor.disponible()) {
            LOG.log(Level.INFO, "Planos DWG: se convierten con el ODA File Converter");
        } else {
            LOG.log(Level.WARNING, "Planos DWG: no se encontró el ODA File Converter; solo se leen planos DXF");
        }
        return new LectorDePlanoDwg(conversor);
    }

    @Bean
    ExportadorDocx exportadorDocx() {
        return new ExportadorDocx();
    }

    /** Recibe todos los lectores registrados: agregar un formato es agregar un bean {@link LectorDePlano}. */
    @Bean
    AnalizarPlano analizarPlano(List<LectorDePlano> lectores) {
        return new AnalizarPlano(lectores);
    }

    @Bean
    GeneradorDescripcion generadorDescripcion(PropiedadesDePlantilla propiedadesDePlantilla) {
        return new GeneradorDescripcion(propiedadesDePlantilla.aPlantilla());
    }

    @Bean
    GenerarDescripcion generarDescripcion(GeneradorDescripcion generador) {
        return new GenerarDescripcion(new CalculadoraGeometrica(), generador);
    }

    @Bean
    ExportarDescripcion exportarDescripcion(GeneradorDescripcion generador, ExportadorDeDescripcion exportador) {
        return new ExportarDescripcion(new CalculadoraGeometrica(), generador, exportador);
    }
}
