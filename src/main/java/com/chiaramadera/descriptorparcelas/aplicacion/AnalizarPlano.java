package com.chiaramadera.descriptorparcelas.aplicacion;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorDePlano;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.Candidato;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.DetectorDeLinderosVecinos;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.DetectorDeParcelas;
import com.chiaramadera.descriptorparcelas.dominio.deteccion.ResultadoDeteccion;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.geometria.CalculadoraGeometrica;
import com.chiaramadera.descriptorparcelas.dominio.modelo.Parcela;
import com.chiaramadera.descriptorparcelas.dominio.validacion.AlertaValidacion;
import com.chiaramadera.descriptorparcelas.dominio.validacion.ValidadorDeCotasDelPlano;
import com.chiaramadera.descriptorparcelas.dominio.validacion.ValidadorDeParcela;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Caso de uso "analizar un plano" (HU-01 a HU-04): lee el archivo con el lector que corresponde a su formato, busca los
 * polígonos que pueden ser parcelas y calcula de cada uno las medidas, los rumbos, los ángulos y la superficie.
 *
 * <p>Los linderos quedan vacíos: en la demo los carga la secretaria (RF-16); detectarlos es parte de v1 (RF-08).
 */
public final class AnalizarPlano {

    private final List<LectorDePlano> lectores;
    private final DetectorDeParcelas detector;
    private final CalculadoraGeometrica calculadora;
    private final ValidadorDeParcela validador;
    private final ValidadorDeCotasDelPlano validadorDeCotas;
    private final DetectorDeLinderosVecinos linderosVecinos;

    /** Con el detector, la calculadora y los validadores con sus tolerancias por defecto. */
    public AnalizarPlano(List<LectorDePlano> lectores) {
        this(
                lectores,
                new DetectorDeParcelas(),
                new CalculadoraGeometrica(),
                new ValidadorDeParcela(),
                new ValidadorDeCotasDelPlano(),
                new DetectorDeLinderosVecinos());
    }

    /** @throws IllegalArgumentException si no hay ningún lector */
    public AnalizarPlano(List<LectorDePlano> lectores, DetectorDeParcelas detector, CalculadoraGeometrica calculadora) {
        this(
                lectores,
                detector,
                calculadora,
                new ValidadorDeParcela(),
                new ValidadorDeCotasDelPlano(),
                new DetectorDeLinderosVecinos());
    }

    /** @throws IllegalArgumentException si no hay ningún lector */
    public AnalizarPlano(
            List<LectorDePlano> lectores,
            DetectorDeParcelas detector,
            CalculadoraGeometrica calculadora,
            ValidadorDeParcela validador) {
        this(
                lectores,
                detector,
                calculadora,
                validador,
                new ValidadorDeCotasDelPlano(),
                new DetectorDeLinderosVecinos());
    }

    /** @throws IllegalArgumentException si no hay ningún lector */
    public AnalizarPlano(
            List<LectorDePlano> lectores,
            DetectorDeParcelas detector,
            CalculadoraGeometrica calculadora,
            ValidadorDeParcela validador,
            ValidadorDeCotasDelPlano validadorDeCotas,
            DetectorDeLinderosVecinos linderosVecinos) {
        if (lectores.isEmpty()) {
            throw new IllegalArgumentException("Hace falta al menos un lector de planos");
        }
        this.lectores = List.copyOf(lectores);
        this.detector = Objects.requireNonNull(detector);
        this.calculadora = Objects.requireNonNull(calculadora);
        this.validador = Objects.requireNonNull(validador);
        this.validadorDeCotas = Objects.requireNonNull(validadorDeCotas);
        this.linderosVecinos = Objects.requireNonNull(linderosVecinos);
    }

    /**
     * Analiza el plano. No cierra el stream.
     *
     * @param nombreArchivo nombre con el que se subió el archivo; su extensión decide el lector
     * @throws FormatoNoSoportadoException si ningún lector entiende ese formato
     * @throws com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException si el archivo está dañado
     */
    public AnalisisDePlano analizar(String nombreArchivo, InputStream archivo) {
        LectorDePlano lector = lectores.stream()
                .filter(candidato -> candidato.soporta(nombreArchivo))
                .findFirst()
                .orElseThrow(() -> new FormatoNoSoportadoException(nombreArchivo));
        Dibujo dibujo = lector.leer(archivo);
        ResultadoDeteccion deteccion = detector.detectar(dibujo);

        List<String> avisos = new ArrayList<>(dibujo.avisos());
        avisos.addAll(deteccion.avisos());
        List<ParcelaDetectada> parcelas = new ArrayList<>();
        for (Candidato candidato : deteccion.candidatos()) {
            ParcelaDetectada parcela = construir(candidato, dibujo, avisos);
            if (parcela != null) {
                parcelas.add(parcela);
            }
        }
        return new AnalisisDePlano(completarLinderosEntreVecinos(parcelas), avisos);
    }

    private List<ParcelaDetectada> completarLinderosEntreVecinos(List<ParcelaDetectada> parcelas) {
        if (parcelas.size() < 2) {
            return parcelas;
        }
        List<DetectorDeLinderosVecinos.Lote> lotes = parcelas.stream()
                .map(p -> new DetectorDeLinderosVecinos.Lote(p.parcela(), p.designacion()))
                .toList();
        List<Parcela> conVecinos = linderosVecinos.completarLinderos(lotes);
        List<ParcelaDetectada> actualizadas = new ArrayList<>(parcelas.size());
        for (int i = 0; i < parcelas.size(); i++) {
            ParcelaDetectada original = parcelas.get(i);
            actualizadas.add(new ParcelaDetectada(
                    conVecinos.get(i), original.designacion(), original.avisos(), original.alertas()));
        }
        return actualizadas;
    }

    /**
     * Arma la parcela del candidato. Si el candidato no forma una parcela válida (por ejemplo, porque dos de sus
     * vértices tienen el mismo nombre), se descarta con un aviso en vez de cortar todo el análisis.
     */
    private @Nullable ParcelaDetectada construir(Candidato candidato, Dibujo dibujo, List<String> avisos) {
        List<@Nullable String> sinLinderos =
                Collections.nCopies(candidato.vertices().size(), null);
        try {
            Parcela parcela =
                    calculadora.construir(null, candidato.vertices(), sinLinderos, candidato.superficieDeclarada());
            List<AlertaValidacion> alertas = new ArrayList<>(validador.validarGeometria(parcela));
            alertas.addAll(validadorDeCotas.validar(parcela, dibujo));
            return new ParcelaDetectada(parcela, candidato.designacion(), candidato.avisos(), alertas);
        } catch (IllegalArgumentException e) {
            avisos.add(
                    "Se descartó el polígono %s: %s".formatted(String.join("-", candidato.nombres()), e.getMessage()));
            return null;
        }
    }
}
