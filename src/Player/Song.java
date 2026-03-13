package Player;

import java.io.*;

public class Song implements Serializable {
    private static final long serialVersionUID = 1L;

    private String nombre;
    private String artista;
    private String duracion;
    private String genero;
    private String rutaArchivo;
    private byte[] imagenBytes; // imagen almacenada como binario

    public Song(String nombre, String artista, String duracion, String genero, String rutaArchivo, byte[] imagenBytes) {
        this.nombre = nombre;
        this.artista = artista;
        this.duracion = duracion;
        this.genero = genero;
        this.rutaArchivo = rutaArchivo;
        this.imagenBytes = imagenBytes;
    }

    public String getNombre() { return nombre; }
    public String getArtista() { return artista; }
    public String getDuracion() { return duracion; }
    public String getGenero() { return genero; }
    public String getRutaArchivo() { return rutaArchivo; }
    public byte[] getImagenBytes() { return imagenBytes; }

    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setArtista(String artista) { this.artista = artista; }
    public void setDuracion(String duracion) { this.duracion = duracion; }
    public void setGenero(String genero) { this.genero = genero; }
    public void setRutaArchivo(String rutaArchivo) { this.rutaArchivo = rutaArchivo; }
    public void setImagenBytes(byte[] imagenBytes) { this.imagenBytes = imagenBytes; }

    @Override
    public String toString() {
        return nombre + " - " + artista + " [" + genero + "] (" + duracion + ")";
    }
}