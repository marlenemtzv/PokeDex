package mx.edu.tesoem.g7s12.p_spinner;

import java.util.ArrayList;
import java.util.List;

/** Mejora 2: filtra la Pokédex por generación y tipo antes de llenar el Spinner. */
public final class FiltroPokedex {
    // Último número nacional de cada generación (1 a 9); lo posterior es la 10
    private static final int[] FIN = {151, 251, 386, 493, 649, 721, 809, 905, 1025};

    private FiltroPokedex() { }

    public static int generacion(int numero) {
        for (int i = 0; i < FIN.length; i++) {
            if (numero <= FIN[i]) return i + 1;
        }
        return FIN.length + 1;
    }

    /** generacion = 0 y tipo = null significan «todos». */
    public static List<Pokemon> filtrar(List<Pokemon> todos, int generacion, String tipo) {
        List<Pokemon> salida = new ArrayList<>();
        for (Pokemon p : todos) {
            boolean porGeneracion = generacion == 0 || generacion(p.getNumero()) == generacion;
            boolean porTipo = tipo == null;
            for (String t : p.getTipos()) {
                if (t.equalsIgnoreCase(tipo)) porTipo = true;
            }
            if (porGeneracion && porTipo) salida.add(p);
        }
        return salida;
    }
}
