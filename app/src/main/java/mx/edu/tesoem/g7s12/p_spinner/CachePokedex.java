package mx.edu.tesoem.g7s12.p_spinner;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.AtomicFile;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Mejora 3: guarda la lista, las fichas y las imágenes en la caché de la app. */
public class CachePokedex {
    public static final long VIGENCIA_LISTA = 24L * 60 * 60 * 1000;       // 1 día
    public static final long VIGENCIA_FICHA = 7L * VIGENCIA_LISTA;        // 7 días
    private static final String TAG = "CachePokedex";
    private final File carpeta;

    public CachePokedex(File carpeta) {
        this.carpeta = carpeta;
    }

    /** Fecha en que se guardó la lista, o 0 si no hay. */
    public long fechaLista() {
        return new File(carpeta, "lista.json").lastModified();
    }

    public boolean fichaVigente(int numero) {
        long fecha = new File(carpeta, "ficha_" + numero + ".json").lastModified();
        return System.currentTimeMillis() - fecha < VIGENCIA_FICHA;
    }

    public void guardarLista(List<Pokemon> lista) {
        try {
            JSONArray arreglo = new JSONArray();
            for (Pokemon p : lista) {
                arreglo.put(new JSONObject()
                        .put("n", p.getNumero())
                        .put("nombre", p.getNombre())
                        .put("tipos", new JSONArray(p.getTipos())));
            }
            escribir("lista.json", arreglo.toString());
        } catch (JSONException e) {
            Log.w(TAG, "No se guardó la lista", e);
        }
    }

    /** Devuelve null si no hay lista guardada o está dañada. */
    public List<Pokemon> leerLista() {
        try {
            JSONArray arreglo = new JSONArray(leer("lista.json"));
            List<Pokemon> lista = new ArrayList<>();
            for (int i = 0; i < arreglo.length(); i++) {
                JSONObject o = arreglo.getJSONObject(i);
                JSONArray t = o.getJSONArray("tipos");
                List<String> tipos = new ArrayList<>();
                for (int k = 0; k < t.length(); k++) tipos.add(t.getString(k));
                lista.add(new Pokemon(o.getInt("n"), o.getString("nombre"), tipos));
            }
            return lista.isEmpty() ? null : lista;
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    public void guardarFicha(int numero, DetallePokemon d) {
        try {
            escribir("ficha_" + numero + ".json", new JSONObject()
                    .put("titulo", d.getTitulo())
                    .put("descripcion", d.getDescripcion())
                    .put("imagen", d.getUrlImagen())
                    .put("pagina", d.getUrlPagina())
                    .toString());
        } catch (JSONException e) {
            Log.w(TAG, "No se guardó la ficha", e);
        }
    }

    public DetallePokemon leerFicha(int numero) {
        try {
            JSONObject o = new JSONObject(leer("ficha_" + numero + ".json"));
            return new DetallePokemon(o.getString("titulo"), o.getString("descripcion"),
                    o.has("imagen") ? o.getString("imagen") : null, o.getString("pagina"));
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    public void guardarImagen(int numero, Bitmap imagen) {
        try (FileOutputStream salida =
                     new FileOutputStream(new File(carpeta, "img_" + numero + ".png"))) {
            imagen.compress(Bitmap.CompressFormat.PNG, 100, salida);
        } catch (IOException e) {
            Log.w(TAG, "No se guardó la imagen", e);
        }
    }

    public Bitmap leerImagen(int numero) {
        return BitmapFactory.decodeFile(new File(carpeta, "img_" + numero + ".png").getPath());
    }

    // AtomicFile evita dejar un archivo a medias si la app se cierra al escribir
    private void escribir(String nombre, String texto) {
        AtomicFile archivo = new AtomicFile(new File(carpeta, nombre));
        FileOutputStream salida = null;
        try {
            salida = archivo.startWrite();
            salida.write(texto.getBytes(StandardCharsets.UTF_8));
            archivo.finishWrite(salida);
        } catch (IOException e) {
            archivo.failWrite(salida);
            Log.w(TAG, "No se pudo escribir " + nombre, e);
        }
    }

    private String leer(String nombre) throws IOException {
        byte[] datos = new AtomicFile(new File(carpeta, nombre)).readFully();
        return new String(datos, StandardCharsets.UTF_8);
    }
}
