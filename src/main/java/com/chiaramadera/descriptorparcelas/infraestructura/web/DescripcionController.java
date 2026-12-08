package com.chiaramadera.descriptorparcelas.infraestructura.web;

import com.chiaramadera.descriptorparcelas.aplicacion.ArchivoExportado;
import com.chiaramadera.descriptorparcelas.aplicacion.ExportarDescripcion;
import com.chiaramadera.descriptorparcelas.aplicacion.GenerarDescripcion;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.DescripcionDto;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.DescripcionLoteDto;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.OpcionesDto;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.ParcelaEntradaDto;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.SolicitudDescripcionDto;
import com.chiaramadera.descriptorparcelas.infraestructura.web.dto.SolicitudExportacionDto;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Texto de la descripción y descarga en Word (HU-07 y HU-08). */
@RestController
@RequestMapping("/api/descripciones")
public class DescripcionController {

    static final MediaType WORD =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final GenerarDescripcion generarDescripcion;
    private final ExportarDescripcion exportarDescripcion;

    public DescripcionController(GenerarDescripcion generarDescripcion, ExportarDescripcion exportarDescripcion) {
        this.generarDescripcion = generarDescripcion;
        this.exportarDescripcion = exportarDescripcion;
    }

    @PostMapping
    public DescripcionDto generar(@Valid @RequestBody SolicitudDescripcionDto solicitud) {
        String texto = generarDescripcion.generar(
                solicitud.parcela().aParcelaEditada(), OpcionesDto.aOpciones(solicitud.opciones()));
        return new DescripcionDto(texto);
    }

    /** Una descripción por cada lote de una subdivisión (HU-10). */
    @PostMapping("/lotes")
    public List<DescripcionLoteDto> generarLotes(@Valid @RequestBody SolicitudExportacionDto solicitud) {
        return generarDescripcion
                .generarVarias(
                        solicitud.parcelas().stream()
                                .map(ParcelaEntradaDto::aParcelaEditada)
                                .toList(),
                        OpcionesDto.aOpciones(solicitud.opciones()))
                .stream()
                .map(DescripcionLoteDto::de)
                .toList();
    }

    /** Un Word con un lote o varios, como adjunto para descargar. */
    @PostMapping("/docx")
    public ResponseEntity<byte[]> exportar(@Valid @RequestBody SolicitudExportacionDto solicitud) {
        ArchivoExportado archivo = exportarDescripcion.exportar(
                solicitud.parcelas().stream()
                        .map(ParcelaEntradaDto::aParcelaEditada)
                        .toList(),
                OpcionesDto.aOpciones(solicitud.opciones()));
        ContentDisposition adjunto = ContentDisposition.attachment()
                .filename(archivo.nombre(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(WORD)
                .header(HttpHeaders.CONTENT_DISPOSITION, adjunto.toString())
                .body(archivo.contenido());
    }
}
