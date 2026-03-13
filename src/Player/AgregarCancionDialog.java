package Player;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import javax.sound.sampled.*;

public class AgregarCancionDialog extends JDialog {

    private Song cancionResultado;
    private String rutaArchivo;
    private byte[] imagenBytes;

    private JTextField txtNombre    = new JTextField(20);
    private JTextField txtArtista   = new JTextField(20);
    private JTextField txtDuracion  = new JTextField(20);
    private JTextField txtRuta      = new JTextField(20);
    private JComboBox<String> cmbGenero;
    private JLabel lblImagenNombre  = new JLabel("Sin imagen");

    public AgregarCancionDialog(JFrame parent) {
        super(parent, "Agregar Canción", true);
        setSize(400, 360);
        setLocationRelativeTo(parent);
        setResizable(false);
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        // Panel de campos
        JPanel campos = new JPanel(new GridLayout(7, 2, 5, 8));
        campos.setBorder(BorderFactory.createEmptyBorder(15, 15, 10, 15));

        String[] generos = {"Pop", "Rock", "Jazz", "Classical", "Hip-Hop",
                            "Electronic", "R&B", "Country", "Latin", "Metal", "Otro"};
        cmbGenero = new JComboBox<>(generos);

        JButton btnArchivo  = new JButton("Buscar...");
        JButton btnImagen   = new JButton("Buscar...");

        btnArchivo.addActionListener(e -> seleccionarAudio());
        btnImagen.addActionListener(e -> seleccionarImagen());

        txtRuta.setEditable(false);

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

        // Botones guardar/cancelar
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
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Audio (WAV, AIFF, AU)", "wav", "aiff", "aif", "au"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = fc.getSelectedFile();
            rutaArchivo = f.getAbsolutePath();

            if (txtNombre.getText().isEmpty())
                txtNombre.setText(f.getName().replaceAll("\\.[^.]+$", ""));

            // Detectar duración automáticamente
            try {
                AudioInputStream ais = AudioSystem.getAudioInputStream(f);
                AudioFormat fmt = ais.getFormat();
                long frames = ais.getFrameLength();
                if (frames > 0 && fmt.getFrameRate() > 0) {
                    long micros = (long)((frames / fmt.getFrameRate()) * 1_000_000);
                    txtDuracion.setText(AudioPlayer.formatearTiempo(micros));
                }
                ais.close();
            } catch (Exception ex) { /* ignorar */ }

            JOptionPane.showMessageDialog(this, "Archivo seleccionado:\n" + f.getName());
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
        String nombre  = txtNombre.getText().trim();
        String artista = txtArtista.getText().trim();
        String duracion = txtDuracion.getText().trim();
        String genero  = (String) cmbGenero.getSelectedItem();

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