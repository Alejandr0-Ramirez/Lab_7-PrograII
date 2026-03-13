package Player;

import com.mpatric.mp3agic.Mp3File;
import com.mpatric.mp3agic.ID3v1;
import com.mpatric.mp3agic.ID3v2;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;

public class AgregarCancionDialog extends JDialog {

    private Song cancionResultado;
    private String rutaArchivo;
    private byte[] imagenBytes;

    private JTextField txtNombre   = new JTextField(20);
    private JTextField txtArtista  = new JTextField(20);
    private JTextField txtDuracion = new JTextField(20);
    private JComboBox<String> cmbGenero;
    private JLabel lblImagenNombre = new JLabel("Sin imagen");

    public AgregarCancionDialog(JFrame parent) {
        super(parent, "Agregar Canción", true);
        setSize(400, 360);
        setLocationRelativeTo(parent);
        setResizable(false);
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        JPanel campos = new JPanel(new GridLayout(7, 2, 5, 8));
        campos.setBorder(BorderFactory.createEmptyBorder(15, 15, 10, 15));

        String[] generos = {"Pop", "Rock", "Jazz", "Classical", "Hip-Hop",
                            "Electronic", "R&B", "Country", "Latin", "Metal", "Otro"};
        cmbGenero = new JComboBox<>(generos);

        JButton btnArchivo = new JButton("Buscar...");
        JButton btnImagen  = new JButton("Buscar...");

        btnArchivo.addActionListener(e -> seleccionarAudio());
        btnImagen.addActionListener(e -> seleccionarImagen());

        campos.add(new JLabel("Nombre:"));
        campos.add(txtNombre);
        campos.add(new JLabel("Artista:"));
        campos.add(txtArtista);
        campos.add(new JLabel("Duración (mm:ss):"));
        campos.add(txtDuracion);
        campos.add(new JLabel("Género:"));
        campos.add(cmbGenero);
        campos.add(new JLabel("Archivo de audio:"));
        campos.add(btnArchivo);
        campos.add(new JLabel("Imagen del álbum:"));
        campos.add(btnImagen);
        campos.add(new JLabel(""));
        campos.add(lblImagenNombre);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnGuardar  = new JButton("Guardar");
        JButton btnCancelar = new JButton("Cancelar");
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
        botones.add(btnCancelar);
        botones.add(btnGuardar);

        add(campos,  BorderLayout.CENTER);
        add(botones, BorderLayout.SOUTH);
    }

    private void seleccionarAudio() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Seleccionar archivo de audio");
        fc.setAcceptAllFileFilterUsed(true);
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Archivos de audio (MP3, WAV, AIFF)", "mp3", "wav", "aiff", "aif", "au"));

        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            rutaArchivo = f.getAbsolutePath();

            if (f.getName().toLowerCase().endsWith(".mp3")) {
                leerMetadatosMp3(f);
            } else {
                // Para WAV solo poner el nombre del archivo
                if (txtNombre.getText().isEmpty())
                    txtNombre.setText(f.getName().replaceAll("\\.[^.]+$", ""));
            }

            JOptionPane.showMessageDialog(this, "Archivo seleccionado:\n" + f.getName());
        }
    }

    private void leerMetadatosMp3(File f) {
        try {
            Mp3File mp3 = new Mp3File(f);

            // --- Duración real del archivo ---
            long segundos = mp3.getLengthInSeconds();
            txtDuracion.setText(String.format("%02d:%02d", segundos / 60, segundos % 60));

            // --- Metadatos ID3v2 (más completo) ---
            if (mp3.hasId3v2Tag()) {
                ID3v2 tag = mp3.getId3v2Tag();

                String titulo  = tag.getTitle();
                String artista = tag.getArtist();

                if (titulo  != null && !titulo.isEmpty())  txtNombre.setText(titulo);
                if (artista != null && !artista.isEmpty()) txtArtista.setText(artista);

                // Imagen embebida en el MP3
                byte[] imgData = tag.getAlbumImage();
                if (imgData != null && imgData.length > 0) {
                    imagenBytes = imgData;
                    lblImagenNombre.setText("Imagen del MP3 (auto)");
                }

            // --- Fallback a ID3v1 ---
            } else if (mp3.hasId3v1Tag()) {
                ID3v1 tag = mp3.getId3v1Tag();

                String titulo  = tag.getTitle();
                String artista = tag.getArtist();

                if (titulo  != null && !titulo.isEmpty())  txtNombre.setText(titulo);
                if (artista != null && !artista.isEmpty()) txtArtista.setText(artista);

            // --- Si no tiene tags, usar nombre del archivo ---
            } else {
                if (txtNombre.getText().isEmpty())
                    txtNombre.setText(f.getName().replaceAll("\\.[^.]+$", ""));
            }

        } catch (Exception e) {
            // Si falla mp3agic, al menos poner el nombre del archivo
            if (txtNombre.getText().isEmpty())
                txtNombre.setText(f.getName().replaceAll("\\.[^.]+$", ""));
            System.err.println("Error leyendo metadatos: " + e.getMessage());
        }
    }

    private void seleccionarImagen() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Imágenes (PNG, JPG)", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            try (FileInputStream fis = new FileInputStream(f);
                 ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = fis.read(buf)) != -1) baos.write(buf, 0, n);
                imagenBytes = baos.toByteArray();
                lblImagenNombre.setText(f.getName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error al leer imagen.");
            }
        }
    }

    private void guardar() {
        String nombre   = txtNombre.getText().trim();
        String artista  = txtArtista.getText().trim();
        String duracion = txtDuracion.getText().trim();
        String genero   = (String) cmbGenero.getSelectedItem();

        if (nombre.isEmpty() || artista.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nombre y Artista son obligatorios.");
            return;
        }
        if (rutaArchivo == null) {
            JOptionPane.showMessageDialog(this, "Debes seleccionar un archivo de audio.");
            return;
        }
        if (duracion.isEmpty()) duracion = "00:00";

        cancionResultado = new Song(nombre, artista, duracion, genero, rutaArchivo, imagenBytes);
        dispose();
    }

    public Song getCancion() { return cancionResultado; }
}