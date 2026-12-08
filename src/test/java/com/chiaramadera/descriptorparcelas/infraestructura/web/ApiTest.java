package com.chiaramadera.descriptorparcelas.infraestructura.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/**
 * La API completa, con la configuración real de Spring (criterios de aceptación del diseño 06). El conversor de DWG
 * apunta a una ruta que no existe, para que el resultado no dependa de si la PC lo tiene instalado.
 */
@SpringBootTest(properties = "descriptor.oda.ejecutable=/ruta/que/no/existe/ODAFileConverter")
@AutoConfigureMockMvc
class ApiTest {

    private static final String RECTANGULO =
            """
            {
              "encabezado": {"departamento": "CORDOBA", "pedania": "TEST", "designacion": "LOTE 1-1"},
              "vertices": [
                {"nombre": "A", "x": 0, "y": 100},
                {"nombre": "B", "x": 200, "y": 100},
                {"nombre": "C", "x": 200, "y": 0},
                {"nombre": "D", "x": 0, "y": 0}
              ]
            }
            """;

    private static final String TEXTO_RECTANGULO = "Inmueble ubicado en el Departamento CORDOBA, Pedanía TEST, que se"
            + " designa como LOTE 1-1, se describe como parcela de 4 lados que partiendo del vértice A con rumbo este"
            + " hasta el vértice B mide 200.00m (Lado A-B); desde el vértice B con rumbo sud y ángulo de 90º00’00”"
            + " hasta el vértice C mide 100.00m (Lado B-C); desde el vértice C con rumbo oeste y ángulo de 90º00’00”"
            + " hasta el vértice D mide 200.00m (Lado C-D); desde el vértice D con rumbo norte y ángulo de 90º00’00”"
            + " hasta el vértice inicial A, cerrando la figura con un ángulo de 90º00’00”, mide 100.00m (Lado D-A)."
            + " Formando una SUPERFICIE de 2Has 0.00m2.";

    @Autowired
    private MockMvc mvc;

    @Test
    void analizaUnPlanoDxf() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "plano-6-lados.dxf", MediaType.APPLICATION_OCTET_STREAM_VALUE, plano("plano-6-lados.dxf"));

        mvc.perform(multipart("/api/planos/analizar").file(archivo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatos.length()").value(1))
                .andExpect(jsonPath("$.candidatos[0].vertices.length()").value(6))
                .andExpect(jsonPath("$.candidatos[0].vertices[0].nombre").value("C"))
                .andExpect(jsonPath("$.candidatos[0].lados[0].nombre").value("C-D"))
                .andExpect(jsonPath("$.candidatos[0].lados[0].medida").value(1500.09))
                .andExpect(jsonPath("$.candidatos[0].lados[0].rumbo").value("noreste"))
                .andExpect(jsonPath("$.candidatos[0].angulos[2]").value("90º07’22”"))
                .andExpect(jsonPath("$.candidatos[0].superficieCalculada").value(425475.55))
                .andExpect(jsonPath("$.candidatos[0].superficieCalculadaTexto").value("42Has 5475.55m2"))
                .andExpect(jsonPath("$.candidatos[0].designacion").value("9999-0001"))
                .andExpect(jsonPath("$.candidatos[0].alertas.length()").value(0))
                .andExpect(jsonPath("$.avisos.length()").value(0));
    }

    @Test
    void rechazaUnFormatoQueNoEsDeAutocad() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "plano.pdf", null, new byte[] {1, 2, 3});

        mvc.perform(multipart("/api/planos/analizar").file(archivo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("FORMATO_NO_SOPORTADO"))
                .andExpect(jsonPath("$.mensaje").value(containsString("DWG o DXF")));
    }

    @Test
    void sinElConversorInstaladoExplicaQueInstalarYComoSeguirConDxf() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "plano.dwg", null, "AC1027 dibujo".getBytes(StandardCharsets.US_ASCII));

        mvc.perform(multipart("/api/planos/analizar").file(archivo))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("LECTOR_NO_DISPONIBLE"))
                .andExpect(jsonPath("$.mensaje").value(containsString("ODA File Converter")))
                .andExpect(jsonPath("$.mensaje").value(containsString("Guardar como → AutoCAD DXF")));
    }

    @Test
    void rechazaUnDwgIlegibleSinIntentarConvertirlo() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "plano.dwg", null, new byte[] {1, 2, 3});

        mvc.perform(multipart("/api/planos/analizar").file(archivo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ARCHIVO_INVALIDO"))
                .andExpect(jsonPath("$.mensaje").value("El archivo no es un DWG válido."));
    }

    @Test
    void rechazaUnDxfIlegible() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "plano.dxf", null, "esto no es un DXF".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/api/planos/analizar").file(archivo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ARCHIVO_INVALIDO"));
    }

    @Test
    void pideElArchivoSiNoVino() throws Exception {
        mvc.perform(multipart("/api/planos/analizar"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("DATOS_INVALIDOS"))
                .andExpect(jsonPath("$.campos[0]").value("archivo"));
    }

    @Test
    void redactaLaDescripcion() throws Exception {
        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": " + RECTANGULO + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value(TEXTO_RECTANGULO));
    }

    @Test
    void redactaLaDescripcionDeUnLoteUrbano() throws Exception {
        String loteUrbano =
                """
                {
                  "encabezado": {
                    "tipoLote": "URBANO",
                    "departamento": "TERCERO ARRIBA",
                    "pedania": "PUNTA DEL AGUA",
                    "tipoJurisdiccion": "MUNICIPALIDAD",
                    "jurisdiccion": "HERNANDO",
                    "calle": "DORREGO s/n",
                    "manzanaOficial": "106",
                    "designacion": "LOTE 102"
                  },
                  "vertices": [
                    {"nombre": "A", "x": 0, "y": 30},
                    {"nombre": "B", "x": 20, "y": 30},
                    {"nombre": "C", "x": 20, "y": 0},
                    {"nombre": "D", "x": 0, "y": 0}
                  ]
                }
                """;

        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": " + loteUrbano + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto")
                        .value(startsWith("Inmueble ubicado en el Departamento TERCERO ARRIBA, Pedanía PUNTA DEL AGUA,"
                                + " Municipalidad de HERNANDO, calle DORREGO s/n, designado como LOTE 102 de la"
                                + " MANZANA OFICIAL 106 que se describe como sigue: PARCELA de 4 lados que")))
                .andExpect(jsonPath("$.texto").value(containsString("Formando una SUPERFICIE de 600.00m2.")));
    }

    @Test
    void generaUnaDescripcionDeLoteUrbanoConComunaYSinManzanaOficial() throws Exception {
        String loteUrbano =
                """
                {
                  "encabezado": {
                    "tipoLote": "URBANO",
                    "departamento": "PUNILLA",
                    "pedania": "SAN ROQUE",
                    "tipoJurisdiccion": "COMUNA",
                    "jurisdiccion": "SAN ANTONIO",
                    "calle": "DORREGO s/n",
                    "designacion": "LOTE 102"
                  },
                  "vertices": [
                    {"nombre": "A", "x": 0, "y": 30},
                    {"nombre": "B", "x": 20, "y": 30},
                    {"nombre": "C", "x": 20, "y": 0},
                    {"nombre": "D", "x": 0, "y": 0}
                  ]
                }
                """;

        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": " + loteUrbano + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto")
                        .value(startsWith("Inmueble ubicado en el Departamento PUNILLA, Pedanía SAN ROQUE,"
                                + " Comuna de SAN ANTONIO, calle DORREGO s/n, designado como LOTE 102"
                                + " que se describe como sigue: PARCELA de 4 lados que")));
    }

    @Test
    void rechazaUnLoteUrbanoSinCalle() throws Exception {
        String sinCalle =
                """
                {
                  "encabezado": {
                    "tipoLote": "URBANO",
                    "departamento": "TERCERO ARRIBA",
                    "pedania": "PUNTA DEL AGUA",
                    "designacion": "LOTE 102"
                  },
                  "vertices": [
                    {"nombre": "A", "x": 0, "y": 30},
                    {"nombre": "B", "x": 20, "y": 30},
                    {"nombre": "C", "x": 20, "y": 0}
                  ]
                }
                """;

        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": " + sinCalle + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("DATOS_INVALIDOS"))
                .andExpect(jsonPath("$.mensaje").value("Falta completar: calle"));
    }

    @Test
    void aplicaLasOpcionesYElVerticeInicial() throws Exception {
        String parcela = RECTANGULO.replace("\"vertices\"", "\"verticeInicial\": \"C\", \"vertices\"");

        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": "
                                + parcela
                                + ", \"opciones\": {\"rumboEnTodosLosLados\": false, \"formatoAngulo\":"
                                + " \"GRADOS_MINUTOS\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value(containsString("partiendo del vértice C con rumbo oeste")))
                .andExpect(jsonPath("$.texto").value(containsString("; desde el vértice D con ángulo de 90º00’")))
                .andExpect(jsonPath("$.texto").value(containsString("cerrando la figura con un ángulo de 90º00’,")));
    }

    @Test
    void generaDescripcionesParaVariosLotes() throws Exception {
        String lote2 = RECTANGULO.replace("LOTE 1-1", "LOTE 1-2");

        mvc.perform(post("/api/descripciones/lotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcelas\": [" + RECTANGULO + ", " + lote2 + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].titulo").value("LOTE 1-1"))
                .andExpect(jsonPath("$[0].texto").value(TEXTO_RECTANGULO))
                .andExpect(jsonPath("$[1].titulo").value("LOTE 1-2"))
                .andExpect(jsonPath("$[1].texto").value(containsString("LOTE 1-2")));
    }

    @Test
    void sinDepartamentoDiceQueCampoFalta() throws Exception {
        String sinDepartamento = RECTANGULO.replace("\"departamento\": \"CORDOBA\", ", "");

        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": " + sinDepartamento + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("DATOS_INVALIDOS"))
                .andExpect(jsonPath("$.campos").value(hasItem(startsWith("parcela.encabezado.departamento"))));
    }

    @Test
    void rechazaVerticesRepetidosConElMensajeDelModelo() throws Exception {
        String repetidos = RECTANGULO.replace("\"nombre\": \"C\"", "\"nombre\": \"A\"");

        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": " + repetidos + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("DATOS_INVALIDOS"))
                .andExpect(jsonPath("$.mensaje").value(containsString("repetido")));
    }

    @Test
    void rechazaUnJsonMalFormado() throws Exception {
        mvc.perform(post("/api/descripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcela\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("DATOS_INVALIDOS"));
    }

    @Test
    void descargaElWord() throws Exception {
        mvc.perform(post("/api/descripciones/docx")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcelas\": [" + RECTANGULO + "]}"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(DescripcionController.WORD))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("DESCRIPCION_LOTE_1-1.docx")));
    }

    @Test
    void elWordNecesitaAlMenosUnaParcela() throws Exception {
        mvc.perform(post("/api/descripciones/docx")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parcelas\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("DATOS_INVALIDOS"))
                .andExpect(jsonPath("$.campos[0]").value(startsWith("parcelas")));
    }

    @Test
    void unaRutaInexistenteSigueRespondiendo404() throws Exception {
        mvc.perform(get("/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    void unMetodoHttpIncorrectoSigueRespondiendo405() throws Exception {
        mvc.perform(get("/api/planos/analizar")).andExpect(status().isMethodNotAllowed());
    }

    private static byte[] plano(String archivo) throws IOException {
        try (InputStream plano = Objects.requireNonNull(
                ApiTest.class.getResourceAsStream("/planos/" + archivo),
                () -> "Falta el plano de ejemplo " + archivo)) {
            return plano.readAllBytes();
        }
    }
}
