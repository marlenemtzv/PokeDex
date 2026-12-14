package mx.edu.tesoem.g7s12.p_spinner;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.content.res.ColorStateList;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.color.MaterialColors;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.DateFormat;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla principal de la Pokédex.
 *
 * Flujo: al iniciar descarga de WikiDex la lista de Pokémon y llena el Spinner.
 * Al elegir un Pokémon en el Spinner (o encontrarlo con el buscador) abre una
 * ficha flotante (PopupWindow) y descarga en ella la descripción y la imagen del
 * artículo. Un toque fuera de la ficha la cierra.
 */
public class MainActivity extends AppCompatActivity
        implements AdapterView.OnItemSelectedListener {

    private static final String TAG = "Pokedex"; // etiqueta de los mensajes en Logcat

    // Vistas de activity_main.xml
    private View raiz;
    private MaterialToolbar barraSuperior;
    private TextInputLayout campoBusqueda;
    private TextInputEditText textoBusqueda;
    private Button botonBuscar;
    private Spinner spinnerPokemon;
    private Button botonVerFicha;
    private LinearProgressIndicator indicadorCarga;
    private TextView textoEstado;
    private Button botonReintentar;

    // Datos: lista que muestra el Spinner (posición 0 = marcador) y su adaptador
    private final List<Pokemon> pokedex = new ArrayList<>();
    private PokemonSpinnerAdapter adaptador;
    private WikiDexCliente wikidex;

    // Ficha flotante abierta (null si no hay) y número de la petición vigente
    private BottomSheetDialog fichaFlotante;

    // Lista completa; «pokedex» contiene solo lo que pasa los filtros
    private final List<Pokemon> completa = new ArrayList<>();
    private CachePokedex cache;
    private Spinner spinnerGeneracion;
    private Spinner spinnerTipo;
    private int solicitudActual = 0;

    // ------------------------------------------------------------------ Ciclo de vida
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        wikidex = new WikiDexCliente();
        enlazarVistas();

        // Borde a borde: la raíz deja espacio para las barras del sistema y el teclado
        int separacionLista =
                getResources().getDimensionPixelSize(R.dimen.separacion_lista_spinner);
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            int tipos = WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime();
            Insets barras = insets.getInsets(tipos);
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom);

            // El Spinner calcula el alto de su lista ignorando la barra de
            // navegación; como la lista de 1025 Pokémon llega al fondo, Android la
            // sube esa altura y tapa el Spinner. Se compensa sumando la altura de
            // la barra al desplazamiento vertical de la lista.
            int barraNavegacion =
                    insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            spinnerPokemon.setDropDownVerticalOffset(separacionLista + barraNavegacion);
            return insets;
        });

        configurarBarraSuperior();
        configurarBuscador();
        configurarSpinner();
        configurarFiltros();
        configurarCarga();
        cache = new CachePokedex(getCacheDir());
        cargarPokedex(false);
    }

    @Override
    protected void onDestroy() {
        cerrarFicha();      // evita «window leaked» si la ficha sigue abierta
        wikidex.cerrar();   // detiene hilos y descarta respuestas pendientes
        super.onDestroy();
    }

    private void enlazarVistas() {
        raiz = findViewById(R.id.main);
        barraSuperior = findViewById(R.id.barraSuperior);
        campoBusqueda = findViewById(R.id.campoBusqueda);
        textoBusqueda = findViewById(R.id.textoBusqueda);
        botonBuscar = findViewById(R.id.botonBuscar);
        spinnerPokemon = findViewById(R.id.spinnerPokemon);
        botonVerFicha = findViewById(R.id.botonVerFicha);
        indicadorCarga = findViewById(R.id.indicadorCarga);
        textoEstado = findViewById(R.id.textoEstado);
        botonReintentar = findViewById(R.id.botonReintentar);
    }

    // ------------------------------------------------------------------ Barra superior
    private void configurarBarraSuperior() {
        // La acción del menú (app:menu) vuelve a descargar la lista
        barraSuperior.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.accion_recargar) {
                cargarPokedex(true);
                return true;
            }
            return false;
        });
    }

    // ------------------------------------------------------------------ Buscador
    private void configurarBuscador() {
        botonBuscar.setOnClickListener(v -> buscarPokemon());

        // La tecla «Buscar» del teclado (imeOptions="actionSearch") equivale al botón
        textoBusqueda.setOnEditorActionListener((v, accion, evento) -> {
            if (accion == EditorInfo.IME_ACTION_SEARCH) {
                buscarPokemon();
                return true;
            }
            return false;
        });

        // Al escribir de nuevo se borran el error y el contador anteriores
        textoBusqueda.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int i, int c, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int i, int a, int c) {
                campoBusqueda.setError(null);
                campoBusqueda.setHelperText(getString(R.string.ayuda_busqueda));
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    /**
     * Busca por nombre (completo o parcial, sin distinguir mayúsculas ni acentos)
     * o por número. Selecciona la coincidencia en el Spinner y abre su ficha. Si
     * se vuelve a pulsar Buscar con el mismo texto, avanza a la siguiente
     * coincidencia (de forma cíclica).
     */
    private void buscarPokemon() {
        Editable editable = textoBusqueda.getText();
        String escrito = editable != null ? editable.toString().trim() : "";
        String consulta = normalizar(escrito);
        if (consulta.isEmpty()) {
            campoBusqueda.setError(getString(R.string.error_busqueda_vacia));
            return;
        }

        // Posiciones del Spinner que coinciden (la 0 es el marcador y se omite)
        List<Integer> coincidencias = new ArrayList<>();
        for (int i = 1; i < pokedex.size(); i++) {
            if (coincide(pokedex.get(i), consulta)) {
                coincidencias.add(i);
            }
        }
        if (coincidencias.isEmpty()) {
            campoBusqueda.setError(
                    getString(R.string.error_sin_coincidencias, escrito));
            return;
        }

        // Primera coincidencia posterior a la selección actual; si no hay, la primera
        int actual = spinnerPokemon.getSelectedItemPosition();
        int indice = 0;
        for (int k = 0; k < coincidencias.size(); k++) {
            if (coincidencias.get(k) > actual) {
                indice = k;
                break;
            }
        }

        campoBusqueda.setError(null);
        campoBusqueda.setHelperText(getString(R.string.ayuda_coincidencia,
                indice + 1, coincidencias.size()));
        ocultarTeclado();
        seleccionarYMostrar(coincidencias.get(indice));
    }

    /** Solo dígitos: compara con el número; si no, busca el texto en el nombre. */
    private static boolean coincide(Pokemon pokemon, String consulta) {
        if (consulta.matches("\\d+")) {
            String sinCeros = consulta.replaceFirst("^0+(?!$)", ""); // «025» → «25»
            return String.valueOf(pokemon.getNumero()).equals(sinCeros);
        }
        return normalizar(pokemon.getNombre()).contains(consulta);
    }

    // ------------------------------------------------------------------ Spinner
    private void configurarSpinner() {
        // La posición 0 es un marcador: la selección inicial no abre ninguna ficha
        pokedex.add(Pokemon.marcador(getString(R.string.spinner_marcador)));
        adaptador = new PokemonSpinnerAdapter(this, pokedex);
        spinnerPokemon.setAdapter(adaptador);
        spinnerPokemon.setOnItemSelectedListener(this);

        // onItemSelected no se repite si se elige la MISMA posición:
        // este botón reabre la ficha del Pokémon elegido
        botonVerFicha.setOnClickListener(v -> {
            Pokemon elegido = (Pokemon) spinnerPokemon.getSelectedItem();
            if (elegido != null && !elegido.esMarcador()) {
                mostrarFicha(elegido);
            }
        });
    }

    /** Se invoca al elegir un elemento distinto del anterior (dedo o setSelection). */
    @Override
    public void onItemSelected(AdapterView<?> padre, View vista,
                               int posicion, long id) {
        Pokemon pokemon = adaptador.getItem(posicion);
        boolean esPokemon = pokemon != null && !pokemon.esMarcador();
        botonVerFicha.setEnabled(esPokemon);
        if (esPokemon) {
            mostrarFicha(pokemon);
        }
    }

    /** Se invoca si la selección desaparece, por ejemplo si el adaptador se vacía. */
    @Override
    public void onNothingSelected(AdapterView<?> padre) {
        botonVerFicha.setEnabled(false);
    }

    /** Selecciona una posición; si ya estaba elegida, abre la ficha directamente. */
    private void seleccionarYMostrar(int posicion) {
        if (spinnerPokemon.getSelectedItemPosition() == posicion) {
            mostrarFicha(pokedex.get(posicion));
        } else {
            spinnerPokemon.setSelection(posicion); // → onItemSelected → mostrarFicha
        }
    }

    // ------------------------------------------------------------------ Carga
    private void configurarCarga() {
        botonReintentar.setOnClickListener(v -> cargarPokedex(true));
    }

    /** Usa la caché si está vigente; si no, descarga. Sin red, usa lo guardado. */
    private void cargarPokedex(boolean forzar) {
        cerrarFicha();
        List<Pokemon> guardada = cache.leerLista();
        boolean vigente = System.currentTimeMillis() - cache.fechaLista()
                < CachePokedex.VIGENCIA_LISTA;
        if (guardada != null && ((vigente && !forzar) || !hayConexion())) {
            mostrarLista(guardada);
            return;
        }
        if (!hayConexion()) {
            mostrarError(getString(R.string.error_sin_conexion));
            return;
        }
        indicadorCarga.show();
        textoEstado.setText(R.string.estado_cargando);
        botonReintentar.setVisibility(View.GONE);
        spinnerPokemon.setEnabled(false);
        botonBuscar.setEnabled(false);

        wikidex.obtenerPokedex(new WikiDexCliente.Respuesta<List<Pokemon>>() {
            @Override
            public void exito(List<Pokemon> lista) {
                cache.guardarLista(lista);
                mostrarLista(lista);
            }

            @Override
            public void error(Exception causa) {
                if (guardada != null) {
                    mostrarLista(guardada);
                } else {
                    mostrarError(getString(R.string.error_carga, causa.getMessage()));
                }
            }
        });
    }

    private void mostrarLista(List<Pokemon> lista) {
        completa.clear();
        completa.addAll(lista);
        spinnerPokemon.setEnabled(true);
        botonBuscar.setEnabled(true);
        botonReintentar.setVisibility(View.GONE);
        indicadorCarga.hide();
        barraSuperior.setSubtitle(getResources().getQuantityString(
                R.plurals.subtitulo_total, lista.size(), lista.size()));
        aplicarFiltros();
    }

    private void mostrarError(String mensaje) {
        indicadorCarga.hide();
        textoEstado.setText(mensaje);
        botonReintentar.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------ Filtros
    private void configurarFiltros() {
        spinnerGeneracion = findViewById(R.id.spinnerGeneracion);
        spinnerTipo = findViewById(R.id.spinnerTipo);
        AdapterView.OnItemSelectedListener alCambiar = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int posicion, long id) {
                aplicarFiltros();
            }

            @Override
            public void onNothingSelected(AdapterView<?> p) {
            }
        };
        llenarFiltro(spinnerGeneracion, R.array.generaciones, alCambiar);
        llenarFiltro(spinnerTipo, R.array.tipos, alCambiar);
    }

    private void llenarFiltro(Spinner spinner, int arreglo,
                              AdapterView.OnItemSelectedListener listener) {
        ArrayAdapter<CharSequence> a = ArrayAdapter.createFromResource(
                this, arreglo, android.R.layout.simple_spinner_item);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(a);
        spinner.setOnItemSelectedListener(listener);
    }

    private void aplicarFiltros() {
        if (completa.isEmpty()) {
            return;
        }
        String tipo = spinnerTipo.getSelectedItemPosition() == 0
                ? null : (String) spinnerTipo.getSelectedItem().toString();
        List<Pokemon> visibles = FiltroPokedex.filtrar(
                completa, spinnerGeneracion.getSelectedItemPosition(), tipo);
        Pokemon marcador = pokedex.get(0);
        pokedex.clear();
        pokedex.add(marcador);
        pokedex.addAll(visibles);
        adaptador.notifyDataSetChanged();
        spinnerPokemon.setSelection(0);
        botonVerFicha.setEnabled(false);
        String fecha = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(new Date(cache.fechaLista()));
        textoEstado.setText(getString(R.string.estado_listo, visibles.size(), fecha));
    }

    // ------------------------------------------------------------------ Ficha flotante
    /** Mejora 1: hoja inferior desplazable, imagen grande y Chips por tipo. */
    private void mostrarFicha(Pokemon pokemon) {
        cerrarFicha();
        View contenido = getLayoutInflater().inflate(R.layout.popup_pokemon, null);
        ((TextView) contenido.findViewById(R.id.textoNumero))
                .setText(pokemon.getNumeroFormateado());
        ((TextView) contenido.findViewById(R.id.textoNombre)).setText(pokemon.getNombre());

        ChipGroup grupoTipos = contenido.findViewById(R.id.grupoTipos);
        for (String tipo : pokemon.getTipos()) {
            Chip chip = new Chip(this);
            chip.setText(tipo);
            chip.setClickable(false);
            colorear(chip, tipo);
            grupoTipos.addView(chip);
        }

        BottomSheetDialog ficha = new BottomSheetDialog(this);
        NestedScrollView desplazable = new NestedScrollView(this);
        desplazable.addView(contenido);
        ficha.setContentView(desplazable);
        ficha.setOnDismissListener(d -> {
            if (fichaFlotante == ficha) {
                fichaFlotante = null;
                solicitudActual++;
            }
        });
        fichaFlotante = ficha;
        ficha.show();
        cargarDescripcion(pokemon, contenido);
    }

    /** Color por familia de tipo usando roles del tema (respeta Material You). */
    private void colorear(Chip chip, String tipo) {
        int fondo;
        int texto;
        if ("Fuego Lucha Dragón".contains(tipo)) {
            fondo = com.google.android.material.R.attr.colorErrorContainer;
            texto = com.google.android.material.R.attr.colorOnErrorContainer;
        } else if ("Agua Hielo Volador Acero".contains(tipo)) {
            fondo = com.google.android.material.R.attr.colorPrimaryContainer;
            texto = com.google.android.material.R.attr.colorOnPrimaryContainer;
        } else if ("Planta Bicho Veneno Hada Psíquico".contains(tipo)) {
            fondo = com.google.android.material.R.attr.colorTertiaryContainer;
            texto = com.google.android.material.R.attr.colorOnTertiaryContainer;
        } else {
            fondo = com.google.android.material.R.attr.colorSecondaryContainer;
            texto = com.google.android.material.R.attr.colorOnSecondaryContainer;
        }
        chip.setChipBackgroundColor(
                ColorStateList.valueOf(MaterialColors.getColor(chip, fondo)));
        chip.setTextColor(MaterialColors.getColor(chip, texto));
    }

    // ------------------------------------------------------------------ Descripción
    private void cargarDescripcion(Pokemon pokemon, View contenido) {
        final int solicitud = ++solicitudActual;
        DetallePokemon guardado = cache.leerFicha(pokemon.getNumero());
        if (guardado != null && (cache.fichaVigente(pokemon.getNumero()) || !hayConexion())) {
            pintarDetalle(pokemon, guardado, contenido, solicitud);
            return;
        }
        wikidex.obtenerDetalle(pokemon.getNombre(),
                new WikiDexCliente.Respuesta<DetallePokemon>() {
            @Override
            public void exito(DetallePokemon detalle) {
                cache.guardarFicha(pokemon.getNumero(), detalle);
                if (solicitud == solicitudActual) {
                    pintarDetalle(pokemon, detalle, contenido, solicitud);
                }
            }

            @Override
            public void error(Exception causa) {
                if (solicitud != solicitudActual) {
                    return;
                }
                if (guardado != null) {
                    pintarDetalle(pokemon, guardado, contenido, solicitud);
                } else {
                    contenido.findViewById(R.id.progresoDetalle).setVisibility(View.GONE);
                    ((TextView) contenido.findViewById(R.id.textoDescripcion))
                            .setText(getString(R.string.ficha_error, causa.getMessage()));
                }
            }
        });
    }

    private void pintarDetalle(Pokemon pokemon, DetallePokemon detalle,
                               View contenido, int solicitud) {
        contenido.findViewById(R.id.progresoDetalle).setVisibility(View.GONE);
        ((TextView) contenido.findViewById(R.id.textoDescripcion)).setText(
                detalle.getDescripcion().isEmpty()
                        ? getString(R.string.ficha_sin_descripcion)
                        : detalle.getDescripcion());
        configurarAcciones(contenido.findViewById(R.id.botonAbrirWikidex),
                detalle.getUrlPagina());

        ImageView imagen = contenido.findViewById(R.id.imagenPokemon);
        Bitmap local = cache.leerImagen(pokemon.getNumero());
        if (local != null) {
            imagen.setPadding(0, 0, 0, 0);
            imagen.setImageBitmap(local);
        } else if (detalle.getUrlImagen() != null) {
            cargarImagen(pokemon, detalle.getUrlImagen(), imagen, solicitud);
        }
    }

    /** Descarga la miniatura y la guarda para verla sin conexión. */
    private void cargarImagen(Pokemon pokemon, String url, ImageView imagen,
                              int solicitud) {
        wikidex.descargarImagen(url, new WikiDexCliente.Respuesta<Bitmap>() {
            @Override
            public void exito(Bitmap bitmap) {
                cache.guardarImagen(pokemon.getNumero(), bitmap);
                if (solicitud == solicitudActual) {
                    imagen.setPadding(0, 0, 0, 0);
                    imagen.setImageBitmap(bitmap);
                }
            }

            @Override
            public void error(Exception causa) {
                Log.w(TAG, "Sin imagen para " + pokemon.getNombre(), causa);
            }
        });
    }

    // ------------------------------------------------------------------ Acciones
    /** Habilita «Ver en WikiDex»: abre el artículo con un Intent implícito. */
    private void configurarAcciones(Button botonWikidex, String urlPagina) {
        botonWikidex.setEnabled(true);
        botonWikidex.setOnClickListener(v -> {
            cerrarFicha();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(urlPagina)));
            } catch (ActivityNotFoundException sinNavegador) {
                Snackbar.make(raiz, R.string.error_sin_navegador,
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void cerrarFicha() {
        if (fichaFlotante != null) {
            fichaFlotante.dismiss(); // dispara el OnDismissListener
        }
    }

    // ------------------------------------------------------------------ Utilidades
    /**
     * Minúsculas, sin acentos y solo letras o dígitos:
     * «Flabébé» → «flabebe», «Mr. Mime» → «mrmime».
     */
    private static String normalizar(String texto) {
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    /** true si la red activa ofrece Internet (requiere ACCESS_NETWORK_STATE). */
    private boolean hayConexion() {
        ConnectivityManager red = getSystemService(ConnectivityManager.class);
        NetworkCapabilities capacidades =
                red.getNetworkCapabilities(red.getActiveNetwork());
        return capacidades != null && capacidades.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void ocultarTeclado() {
        WindowCompat.getInsetsController(getWindow(), textoBusqueda)
                .hide(WindowInsetsCompat.Type.ime());
        textoBusqueda.clearFocus();
    }
}
