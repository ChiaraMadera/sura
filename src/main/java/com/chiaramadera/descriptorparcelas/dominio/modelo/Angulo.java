package com.chiaramadera.descriptorparcelas.dominio.modelo;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * Ángulo en grados, minutos y segundos.
 * <p>
 * Se guarda como total de segundos enteros para que sumar muchos ángulos no acumule errores de redondeo. Puede ser
 * negativo, como resultado de una resta.
 */
public record Angulo(int totalSegundos) implements Comparable<Angulo> {

    private static final int SEGUNDOS_POR_GRADO = 3600;
    private static final int SEGUNDOS_POR_MINUTO = 60;
    private static final int MINUTOS_POR_GRADO = 60;
    private static final int MEDIO_MINUTO_EN_SEGUNDOS = SEGUNDOS_POR_MINUTO / 2;

    /**
     * Grados, minutos y segundos separados por símbolos (° º ' ’ ′ " ” ″) o por espacios. La marca final de segundos
     * es opcional, porque hay descripciones reales que la omiten o usan una comilla simple.
     *
     * <p>Los espacios usan cuantificadores posesivos ({@code *+}, {@code ++}): cada espacio se lee de una sola forma y
     * la expresión no retrocede, así el tiempo crece en forma lineal con el largo del texto (SonarCloud S5852).
     */
    private static final Pattern FORMATO = Pattern.compile("^\\s*+(\\d{1,3})(?:\\s*+[°º]\\s*+|\\s++)"
            + "(\\d{1,2})(?:\\s*+['’′]\\s*+|\\s++)"
            + "(\\d{1,2})\\s*+(?:[\"”″]|''|’’|['’])?\\s*+$");

    public static Angulo deGrados(double grados) {
        return new Angulo((int) Math.round(grados * SEGUNDOS_POR_GRADO));
    }

    /** @throws IllegalArgumentException si los minutos o segundos están fuera de 0–59, o los grados son negativos */
    public static Angulo deGms(int grados, int minutos, int segundos) {
        if (grados < 0 || minutos < 0 || minutos > 59 || segundos < 0 || segundos > 59) {
            throw new IllegalArgumentException("Ángulo inválido: %d° %d' %d\"".formatted(grados, minutos, segundos));
        }
        return new Angulo(grados * SEGUNDOS_POR_GRADO + minutos * SEGUNDOS_POR_MINUTO + segundos);
    }

    /**
     * Lee un ángulo escrito.
     *
     * @throws IllegalArgumentException si el texto no es un ángulo válido
     */
    public static Angulo parse(@Nullable String texto) {
        if (texto == null) {
            throw new IllegalArgumentException("Ángulo inválido: el texto está vacío");
        }
        Matcher m = FORMATO.matcher(texto);
        if (!m.matches()) {
            throw new IllegalArgumentException("Ángulo inválido: \"" + texto + "\"");
        }
        return deGms(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)));
    }

    public int grados() {
        return Math.abs(totalSegundos) / SEGUNDOS_POR_GRADO;
    }

    public int minutos() {
        return Math.abs(totalSegundos) % SEGUNDOS_POR_GRADO / SEGUNDOS_POR_MINUTO;
    }

    public int segundos() {
        return Math.abs(totalSegundos) % SEGUNDOS_POR_MINUTO;
    }

    public Angulo mas(Angulo otro) {
        return new Angulo(totalSegundos + otro.totalSegundos);
    }

    public Angulo menos(Angulo otro) {
        return new Angulo(totalSegundos - otro.totalSegundos);
    }

    @Override
    public int compareTo(Angulo otro) {
        return Integer.compare(totalSegundos, otro.totalSegundos);
    }

    /** Formato redondeado al minuto más cercano: {@code 90º02’}. */
    public String enGradosYMinutos() {
        int totalMinutos = (Math.abs(totalSegundos) + MEDIO_MINUTO_EN_SEGUNDOS) / SEGUNDOS_POR_MINUTO;
        String signo = totalSegundos < 0 && totalMinutos > 0 ? "-" : "";
        return String.format(
                Locale.ROOT, "%s%dº%02d’", signo, totalMinutos / MINUTOS_POR_GRADO, totalMinutos % MINUTOS_POR_GRADO);
    }

    /** Formato de la oficina: {@code 90º02’20”}. */
    @Override
    public String toString() {
        String signo = totalSegundos < 0 ? "-" : "";
        // Locale.ROOT: los dígitos son siempre 0-9, sin importar el idioma del sistema
        return String.format(Locale.ROOT, "%s%dº%02d’%02d”", signo, grados(), minutos(), segundos());
    }
}
