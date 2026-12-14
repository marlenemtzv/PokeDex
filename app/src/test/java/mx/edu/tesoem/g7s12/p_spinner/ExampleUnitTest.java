package mx.edu.tesoem.g7s12.p_spinner;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ExampleUnitTest {
    @Test
    public void generacionPorNumero() {
        assertEquals(1, FiltroPokedex.generacion(151));
        assertEquals(2, FiltroPokedex.generacion(152));
        assertEquals(9, FiltroPokedex.generacion(1025));
    }
}
