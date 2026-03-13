package Player;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Timer;
import java.util.TimerTask;

public class MusicPlayerGUI extends JFrame {

    // --- Componentes ---
    private JTextField txtNombre   = new JTextField("Sin canción seleccionada");
    private JTextField txtArtista  = new JTextField("-");
    private JTextField txtDuracion = new JTextField("00:00");
    private JTextField txtGenero   = new JTextField("-");
    private JLabel     lblImagen   = new JLabel();
    private JProgressBar barProgreso = new JProgressBar(0, 100);
    private JLabel     lblTiempo   = new JLabel("00:00 / 00:00");
    private JList<String> lista    = new JList<>();
    private DefaultListModel<String> modeloLista = new DefaultListModel<>();
    private JLabel lblEstado       = new JLabel("Estado: Detenido");

    // --- Lógica ---
    private PlaylistManager playlist     = new PlaylistManager();
    private AudioPlayer     player       = new AudioPlayer();
    private int             indiceActual = -1;
    private Timer           timer;

    public MusicPlayerGUI() {
        setTitle("Reproductor de Música");
        setSize(700, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        player.setAlTerminar(() -> SwingUtilities.invokeLater(() -> {
            barProgreso.setValue(0);
            lblTiempo.setText("00:00 / 00:00");
            lblEstado.setText("Estado: Detenido");
            pararTimer();
        }));

        initComponents();
        refrescarLista();

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                player.detener();
                if (timer != null) timer.cancel();
            }
        });
    }

    private void initComponents() {
        setLayout(new BorderLayout(5, 5));

        // ── Panel izquierdo ─────────────────────────────────────────────
        JPanel panelInfo = new JPanel();
        panelInfo.setLayout(new BoxLayout(panelInfo, BoxLayout.Y_AXIS));
        panelInfo.setBorder(BorderFactory.createTitledBorder("Canción actual"));
        panelInfo.setPreferredSize(new Dimension(220, 0));

        lblImagen.setPreferredSize(new Dimension(180, 180));
        lblImagen.setMinimumSize(new Dimension(180, 180));
        lblImagen.setMaximumSize(new Dimension(180, 180));
        lblImagen.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        lblImagen.setHorizontalAlignment(SwingConstants.CENTER);
        lblImagen.setText("Sin imagen");
        lblImagen.setAlignmentX(Component.CENTER_ALIGNMENT);

        txtNombre.setEditable(false);
        txtArtista.setEditable(false);
        txtDuracion.setEditable(false);
        txtGenero.setEditable(false);

        panelInfo.add(Box.createVerticalStrut(8));
        panelInfo.add(lblImagen);
        panelInfo.add(Box.createVerticalStrut(8));
        panelInfo.add(new JLabel("Nombre:"));
        panelInfo.add(txtNombre);
        panelInfo.add(new JLabel("Artista:"));
        panelInfo.add(txtArtista);
        panelInfo.add(new JLabel("Duración:"));
        panelInfo.add(txtDuracion);
        panelInfo.add(new JLabel("Género:"));
        panelInfo.add(txtGenero);

        // ── Panel derecho: lista ────────────────────────────────────────
        lista.setModel(modeloLista);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) mostrarInfoSeleccionada();
        });
        lista.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) accionSelect();
            }
        });

        JScrollPane scroll = new JScrollPane(lista);
        scroll.setBorder(BorderFactory.createTitledBorder("Lista de reproducción"));

        JButton btnAdd    = new JButton("Add");
        JButton btnSelect = new JButton("Select");
        JButton btnRemove = new JButton("Remove");

        btnAdd.addActionListener(e -> accionAdd());
        btnSelect.addActionListener(e -> accionSelect());
        btnRemove.addActionListener(e -> accionRemove());

        JPanel panelGestion = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelGestion.add(btnAdd);
        panelGestion.add(btnSelect);
        panelGestion.add(btnRemove);

        JPanel panelDerecho = new JPanel(new BorderLayout(3, 3));
        panelDerecho.add(scroll, BorderLayout.CENTER);
        panelDerecho.add(panelGestion, BorderLayout.SOUTH);

        // ── Panel inferior: controles ───────────────────────────────────
        JButton btnPlay  = new JButton("Play");
        JButton btnPause = new JButton("Pause");
        JButton btnStop  = new JButton("Stop");

        btnPlay.addActionListener(e -> accionPlay());
        btnPause.addActionListener(e -> accionPause());
        btnStop.addActionListener(e -> accionStop());

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.CENTER));
        panelBotones.add(btnPlay);
        panelBotones.add(btnPause);
        panelBotones.add(btnStop);

        JPanel panelSur = new JPanel(new BorderLayout(3, 3));
        panelSur.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        panelSur.add(panelBotones, BorderLayout.NORTH);
        panelSur.add(barProgreso,  BorderLayout.CENTER);
        panelSur.add(lblTiempo,    BorderLayout.EAST);
        panelSur.add(lblEstado,    BorderLayout.SOUTH);

        add(panelInfo,    BorderLayout.WEST);
        add(panelDerecho, BorderLayout.CENTER);
        add(panelSur,     BorderLayout.SOUTH);
    }

    // ── Acciones reproducción ───────────────────────────────────────────

    private void accionPlay() {
        // FIX 3: Si ya está reproduciendo, no hacer nada
        if (player.getEstado() == AudioPlayer.Estado.REPRODUCIENDO) return;

        // Si está pausado → reanudar
        if (player.getEstado() == AudioPlayer.Estado.PAUSADO) {
            Song s = playlist.obtenerCancion(indiceActual);
            if (s != null) {
                player.reanudar(s.getRutaArchivo());
                iniciarTimer();
                lblEstado.setText("Estado: Reproduciendo");
            }
            return;
        }

        // Detenido → cargar y reproducir
        if (indiceActual < 0) {
            if (modeloLista.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No hay canciones en la lista.");
                return;
            }
            cargarCancion(lista.getSelectedIndex() >= 0 ? lista.getSelectedIndex() : 0);
        }

        player.play();
        iniciarTimer();
        lblEstado.setText("Estado: Reproduciendo");
    }

    private void accionPause() {
        AudioPlayer.Estado e = player.getEstado();
        if (e == AudioPlayer.Estado.REPRODUCIENDO) {
            player.pause();
            pararTimer();
            lblEstado.setText("Estado: Pausado");
        } else if (e == AudioPlayer.Estado.PAUSADO) {
            Song s = playlist.obtenerCancion(indiceActual);
            if (s != null) {
                player.reanudar(s.getRutaArchivo());
                iniciarTimer();
                lblEstado.setText("Estado: Reproduciendo");
            }
        }
    }

    private void accionStop() {
        player.detener();
        pararTimer();
        barProgreso.setValue(0);
        lblTiempo.setText("00:00 / 00:00");
        lblEstado.setText("Estado: Detenido");

        // FIX 2: Recargar la canción para que Play funcione después del Stop
        if (indiceActual >= 0) {
            Song s = playlist.obtenerCancion(indiceActual);
            if (s != null) {
                player.cargar(s.getRutaArchivo());
                // No llamamos play(), solo dejamos cargado
            }
        }
    }

    // ── Acciones lista ──────────────────────────────────────────────────

    private void accionAdd() {
        AgregarCancionDialog dlg = new AgregarCancionDialog(this);
        dlg.setVisible(true);
        Song nueva = dlg.getCancion();
        if (nueva != null) {
            playlist.agregarCancion(nueva);
            refrescarLista();
            JOptionPane.showMessageDialog(this, "Canción agregada: " + nueva.getNombre());
        }
    }

    private void accionSelect() {
        int idx = lista.getSelectedIndex();
        if (idx < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una canción de la lista.");
            return;
        }
        cargarCancion(idx);
        player.play();
        iniciarTimer();
        lblEstado.setText("Estado: Reproduciendo");
    }

    private void accionRemove() {
        int idx = lista.getSelectedIndex();
        if (idx < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona una canción para eliminar.");
            return;
        }
        Song s = playlist.obtenerCancion(idx);
        int resp = JOptionPane.showConfirmDialog(this,
            "¿Eliminar \"" + s.getNombre() + "\"?",
            "Confirmar", JOptionPane.YES_NO_OPTION);
        if (resp == JOptionPane.YES_OPTION) {
            if (idx == indiceActual) {
                player.detener();
                pararTimer();
                barProgreso.setValue(0);
                lblTiempo.setText("00:00 / 00:00");
                lblEstado.setText("Estado: Detenido");
                indiceActual = -1;
                limpiarInfo();
            } else if (idx < indiceActual) {
                indiceActual--;
            }
            playlist.eliminarCancion(idx);
            refrescarLista();
        }
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private void cargarCancion(int idx) {
        Song s = playlist.obtenerCancion(idx);
        if (s == null) return;
        player.detener();
        pararTimer();
        barProgreso.setValue(0);
        lblTiempo.setText("00:00 / 00:00");

        boolean ok = player.cargar(s.getRutaArchivo());
        if (!ok) {
            JOptionPane.showMessageDialog(this,
                "No se pudo cargar:\n" + s.getRutaArchivo()
                + "\n\nFormatos soportados: MP3, WAV, AIFF, AU");
            return;
        }
        indiceActual = idx;
        lista.setSelectedIndex(idx);
        mostrarInfo(s);
    }

    private void mostrarInfo(Song s) {
        txtNombre.setText(s.getNombre());
        txtArtista.setText(s.getArtista());
        txtDuracion.setText(s.getDuracion());
        txtGenero.setText(s.getGenero());
        if (s.getImagenBytes() != null && s.getImagenBytes().length > 0) {
            ImageIcon icon = new ImageIcon(s.getImagenBytes());
            Image img = icon.getImage().getScaledInstance(180, 180, Image.SCALE_SMOOTH);
            lblImagen.setIcon(new ImageIcon(img));
            lblImagen.setText("");
        } else {
            lblImagen.setIcon(null);
            lblImagen.setText("Sin imagen");
        }
    }

    private void limpiarInfo() {
        txtNombre.setText("Sin canción seleccionada");
        txtArtista.setText("-");
        txtDuracion.setText("00:00");
        txtGenero.setText("-");
        lblImagen.setIcon(null);
        lblImagen.setText("Sin imagen");
    }

    private void mostrarInfoSeleccionada() {
        int idx = lista.getSelectedIndex();
        if (idx < 0) return;
        Song s = playlist.obtenerCancion(idx);
        if (s == null) return;
        // Si hay cancion reproduciendose, no tocar txtDuracion para no afectar el timer
        boolean reproduciendo = player.getEstado() != AudioPlayer.Estado.DETENIDO;
        txtNombre.setText(s.getNombre());
        txtArtista.setText(s.getArtista());
        txtGenero.setText(s.getGenero());
        if (!reproduciendo || idx == indiceActual) txtDuracion.setText(s.getDuracion());
        if (s.getImagenBytes() != null && s.getImagenBytes().length > 0) {
            javax.swing.ImageIcon icon = new javax.swing.ImageIcon(s.getImagenBytes());
            java.awt.Image img = icon.getImage().getScaledInstance(180, 180, java.awt.Image.SCALE_SMOOTH);
            lblImagen.setIcon(new javax.swing.ImageIcon(img));
            lblImagen.setText("");
        } else {
            lblImagen.setIcon(null);
            lblImagen.setText("Sin imagen");
        }
    }

    private void refrescarLista() {
        modeloLista.clear();
        for (Song s : playlist.getCanciones())
            modeloLista.addElement(s.getNombre() + " - " + s.getArtista() + " (" + s.getDuracion() + ")");
    }

    // Convierte "mm:ss" del campo duración a segundos
    private long duracionCancionEnSegundos() {
        try {
            String txt = txtDuracion.getText().trim();
            String[] partes = txt.split(":");
            long min = Long.parseLong(partes[0]);
            long seg = Long.parseLong(partes[1]);
            return min * 60 + seg;
        } catch (Exception e) {
            return 0;
        }
    }

    private void iniciarTimer() {
        pararTimer();
        timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    if (player.getEstado() != AudioPlayer.Estado.REPRODUCIENDO) return;

                    if (player.esMp3()) {
                        long pos = player.getPosicionSegundosMp3();
                        long dur = duracionCancionEnSegundos();
                        if (dur > 0) {
                            int pct = (int)((pos * 100) / dur);
                            barProgreso.setValue(Math.min(pct, 100));
                            lblTiempo.setText(
                                AudioPlayer.formatearTiempo(pos) + " / " +
                                AudioPlayer.formatearTiempo(dur));
                        } else {
                            lblTiempo.setText(AudioPlayer.formatearTiempo(pos));
                        }
                    } else {
                        long dur = player.getDuracion();
                        long pos = player.getPosicion();
                        if (dur > 0) {
                            barProgreso.setValue((int)((pos * 100) / dur));
                            lblTiempo.setText(
                                AudioPlayer.formatearTiempoMicros(pos) + " / " +
                                AudioPlayer.formatearTiempoMicros(dur));
                            if (pos >= dur - 50_000) accionStop();
                        }
                    }
                });
            }
        }, 0, 500);
    }

    private void pararTimer() {
        if (timer != null) { timer.cancel(); timer = null; }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MusicPlayerGUI().setVisible(true));
    }
}