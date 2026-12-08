package com.chiaramadera.descriptorparcelas.infraestructura.configuracion;

import com.chiaramadera.descriptorparcelas.dominio.descripcion.PlantillaDescripcion;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Permite ajustar frases de la descripción desde {@code application.properties} o un archivo externo junto al JAR sin
 * recompilar (RF-24).
 */
@ConfigurationProperties(prefix = "descriptor")
public class PropiedadesDePlantilla {

    private Map<String, String> plantilla = new HashMap<>();

    public Map<String, String> getPlantilla() {
        return plantilla;
    }

    public void setPlantilla(Map<String, String> plantilla) {
        this.plantilla = plantilla;
    }

    public PlantillaDescripcion aPlantilla() {
        return PlantillaDescripcion.desdeMapa(plantilla);
    }
}
