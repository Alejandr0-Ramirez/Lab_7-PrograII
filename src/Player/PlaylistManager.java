package Player;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class PlaylistManager {
    private static final String ARCHIVO_PLAYLIST = "playlist.dat";
    private List<Song> canciones;

    public PlaylistManager() {
        canciones = new ArrayList<>();
        cargarDesdeArchivo();
    }

    public void agregarCancion(Song cancion) {
        canciones.add(cancion);
        guardarEnArchivo();
    }

    public void eliminarCancion(int indice) {
        if (indice >= 0 && indice < canciones.size()) {
            canciones.remove(indice);
            guardarEnArchivo();
        }
    }

    public Song obtenerCancion(int indice) {
        if (indice >= 0 && indice < canciones.size()) {
            return canciones.get(indice);
        }
        return null;
    }

    public List<Song> getCanciones() {
        return canciones;
    }

    public int getTamano() {
        return canciones.size();
    }

    // Guardar lista en archivo binario usando ObjectOutputStream
    private void guardarEnArchivo() {
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new BufferedOutputStream(new FileOutputStream(ARCHIVO_PLAYLIST)))) {
            oos.writeObject(canciones);
            oos.flush();
        } catch (IOException e) {
            System.err.println("Error al guardar playlist: " + e.getMessage());
        }
    }

    // Cargar lista desde archivo binario usando ObjectInputStream
    @SuppressWarnings("unchecked")
    private void cargarDesdeArchivo() {
        File archivo = new File(ARCHIVO_PLAYLIST);
        if (!archivo.exists()) return;

        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(new FileInputStream(archivo)))) {
            Object obj = ois.readObject();
            if (obj instanceof List) {
                canciones = (List<Song>) obj;
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Error al cargar playlist: " + e.getMessage());
            canciones = new ArrayList<>();
        }
    }
}