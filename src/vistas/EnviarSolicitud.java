package vistas;

import cocochat_cliente.ConexionChat;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import protocolo.Protocolo.Fila;
import protocolo.Protocolo.Respuesta;

/**
 * Pantalla "Enviar solicitud de amistad".
 * Muestra la lista de usuarios registrados disponibles y permite enviarles
 * una solicitud de amistad al servidor mediante la acción SOLICITAR.
 */
public class EnviarSolicitud extends JPanel {

    private static final Color AMARILLO = new Color(255, 221, 89);
    private static final Color VERDE = new Color(128, 219, 90);

    private static final int ALTO_FILA = 50;
    private static final int ANCHO_NOMBRE = 240;
    private static final int ANCHO_BOTON_ENVIAR = 110;
    private static final int ANCHO_BOTON_REGRESAR = 130;

    private static final String[] VOCALES_BUSQUEDA = {"@", ".", "a", "e", "i", "o", "u"};

    private final Runnable volver;
    private final JPanel listaUsuarios = new JPanel(new GridBagLayout());
    private final JLabel estado = new JLabel(" ", SwingConstants.CENTER);
    private final List<JButton> botonesEnviar = new ArrayList<>();
    private final Set<Integer> solicitudesEnviadas = new HashSet<>();

    private ConexionChat conexion;
    private boolean ocupado;

    public EnviarSolicitud() {
        this(() -> {});
    }

    public EnviarSolicitud(Runnable volver) {
        super(new BorderLayout(0, 12));
        this.volver = volver != null ? volver : () -> {};

        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(900, 506));
        setBorder(BorderFactory.createEmptyBorder(15, 40, 12, 40));

        add(crearCabecera(), BorderLayout.NORTH);
        add(crearCentro(), BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);

        // Carga datos de ejemplo inicialmente (mientras no se haya iniciado sesión)
        mostrarVistaPrevia();

        // CardLayout avisa cada vez que esta pantalla se muestra.
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent evento) {
                if (conexion != null) {
                    cargarUsuarios();
                }
            }
        });
    }

    /** Se llama después de un LOGIN o REGISTRO exitoso con la misma conexión autenticada. */
    public void iniciarSesion(ConexionChat conexionAutenticada) {
        this.conexion = conexionAutenticada;
        this.solicitudesEnviadas.clear();
        cargarUsuarios();
    }

    /** Limpia la sesión y regresa a la vista previa al cerrar sesión. */
    public void finalizarSesion() {
        this.conexion = null;
        this.ocupado = false;
        this.solicitudesEnviadas.clear();
        mostrarVistaPrevia();
    }

    private JPanel crearCabecera() {
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);

        JButton btnRegresar = new JButton("REGRESAR");
        darEstilo(btnRegresar, AMARILLO, 14f);
        btnRegresar.setPreferredSize(new Dimension(ANCHO_BOTON_REGRESAR, 48));
        btnRegresar.addActionListener(e -> {
            volver.run();
            irAlPanelPrincipal();
        });

        JPanel izquierda = new JPanel(new GridBagLayout());
        izquierda.setOpaque(false);
        izquierda.add(btnRegresar);

        JLabel titulo = new JLabel("Enviar solicitud de amistad", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 40));
        titulo.setForeground(Color.BLACK);

        cabecera.add(izquierda, BorderLayout.WEST);
        cabecera.add(titulo, BorderLayout.CENTER);
        cabecera.add(Box.createHorizontalStrut(ANCHO_BOTON_REGRESAR), BorderLayout.EAST);
        return cabecera;
    }

    private JPanel crearCentro() {
        JPanel contenedorCentral = new JPanel(new GridBagLayout());
        contenedorCentral.setOpaque(false);

        JPanel columna = new JPanel(new BorderLayout(0, 14));
        columna.setOpaque(false);
        columna.setPreferredSize(new Dimension(370, 360));

        JLabel subtitulo = new JLabel("Lista de usuarios", SwingConstants.CENTER);
        subtitulo.setFont(new Font("Arial", Font.BOLD, 22));
        subtitulo.setForeground(Color.BLACK);
        columna.add(subtitulo, BorderLayout.NORTH);

        listaUsuarios.setBackground(Color.WHITE);

        JScrollPane scroll = new JScrollPane(listaUsuarios);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        columna.add(scroll, BorderLayout.CENTER);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1.0;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.VERTICAL;
        c.anchor = GridBagConstraints.NORTH;
        c.insets = new Insets(8, 0, 0, 0);
        contenedorCentral.add(columna, c);

        return contenedorCentral;
    }

    private void darEstilo(JButton boton, Color fondo, float tamano) {
        boton.setBackground(fondo);
        boton.setForeground(Color.BLACK);
        boton.setFont(new Font("Arial", Font.BOLD, 14).deriveFont(tamano));
        boton.setOpaque(true);
        boton.setContentAreaFilled(true);
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
    }

    private void mostrarVistaPrevia() {
        List<Fila> ejemplo = List.of(
                new Fila(1, "USUARIO", ""),
                new Fila(2, "USUARIO", ""),
                new Fila(3, "USUARIO", ""),
                new Fila(4, "USUARIO", ""),
                new Fila(5, "USUARIO", ""),
                new Fila(6, "USUARIO", "")
        );
        mostrarUsuarios(ejemplo);
        estado.setText("Inicia sesión para cargar los usuarios del servidor.");
    }

    /** Consulta en segundo plano la lista de usuarios registrados que aún no son amigos. */
    public void cargarUsuarios() {
        ConexionChat sesion = conexion;
        if (sesion == null || ocupado) {
            return;
        }

        ocupado = true;
        actualizarControles();
        estado.setText("Cargando usuarios…");

        new SwingWorker<List<Fila>, Void>() {
            @Override
            protected List<Fila> doInBackground() throws IOException {
                Map<Integer, Fila> encontrados = new LinkedHashMap<>();

                // El servidor busca por coincidencia en nombre o correo.
                // todo correo válido contiene '@' y '.', por lo que "@" devuelve todos los usuarios.
                for (String criterio : VOCALES_BUSQUEDA) {
                    Respuesta r = sesion.pedir("BUSCAR", criterio);
                    if (r.correcta()) {
                        for (Fila fila : r.filas()) {
                            encontrados.putIfAbsent(fila.id(), fila);
                        }
                    }
                    if (!encontrados.isEmpty() && "@".equals(criterio)) {
                        break;
                    }
                }

                // Se excluyen quienes ya son amigos o ya enviaron una solicitud pendiente
                Respuesta amigos = sesion.pedir("AMIGOS");
                if (amigos.correcta()) {
                    for (Fila amigo : amigos.filas()) {
                        encontrados.remove(amigo.id());
                    }
                }

                Respuesta pendientes = sesion.pedir("SOLICITUDES");
                if (pendientes.correcta()) {
                    for (Fila pendiente : pendientes.filas()) {
                        encontrados.remove(pendiente.id());
                    }
                }

                return new ArrayList<>(encontrados.values());
            }

            @Override
            protected void done() {
                ocupado = false;
                if (sesion == conexion) {
                    try {
                        List<Fila> usuarios = get();
                        mostrarUsuarios(usuarios);
                        estado.setText(usuarios.isEmpty()
                                ? "No hay usuarios disponibles para enviar solicitud."
                                : "Usuarios disponibles: " + usuarios.size());
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException error) {
                        estado.setText("Se perdió la conexión. Vuelve a iniciar sesión.");
                        conexion = null;
                    }
                }
                actualizarControles();
            }
        }.execute();
    }

    /** Dibuja las filas con el nombre del usuario a la izquierda y el botón ENVIAR a la derecha. */
    public void mostrarUsuarios(List<Fila> usuarios) {
        listaUsuarios.removeAll();
        botonesEnviar.clear();

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;

        for (int i = 0; i < usuarios.size(); i++) {
            Fila usuario = usuarios.get(i);
            int bordeSuperior = (i == 0) ? 2 : 0;

            JLabel nombre = new JLabel(usuario.titulo());
            nombre.putClientProperty("html.disable", Boolean.TRUE);
            nombre.setFont(new Font("Arial", Font.PLAIN, 18));
            nombre.setForeground(Color.BLACK);
            nombre.setOpaque(true);
            nombre.setBackground(Color.WHITE);
            if (usuario.detalle() != null && !usuario.detalle().isEmpty()) {
                nombre.setToolTipText(usuario.detalle());
            }
            nombre.setPreferredSize(new Dimension(ANCHO_NOMBRE, ALTO_FILA));
            nombre.setMinimumSize(new Dimension(180, ALTO_FILA));
            nombre.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(bordeSuperior, 2, 2, 0, Color.BLACK),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
            ));

            boolean yaEnviada = solicitudesEnviadas.contains(usuario.id());
            JButton btnEnviar = new JButton(yaEnviada ? "ENVIADA" : "ENVIAR");
            btnEnviar.setBackground(yaEnviada ? Color.LIGHT_GRAY : VERDE);
            btnEnviar.setForeground(Color.BLACK);
            btnEnviar.setFont(new Font("Arial", Font.PLAIN, 14));
            btnEnviar.setPreferredSize(new Dimension(ANCHO_BOTON_ENVIAR, ALTO_FILA));
            btnEnviar.setMinimumSize(new Dimension(ANCHO_BOTON_ENVIAR, ALTO_FILA));
            btnEnviar.setOpaque(true);
            btnEnviar.setContentAreaFilled(true);
            btnEnviar.setFocusPainted(false);
            btnEnviar.setEnabled(!yaEnviada);
            btnEnviar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btnEnviar.setBorder(BorderFactory.createMatteBorder(bordeSuperior, 2, 2, 2, Color.BLACK));

            btnEnviar.addActionListener(e -> enviarSolicitud(usuario, btnEnviar));
            botonesEnviar.add(btnEnviar);

            c.gridx = 0;
            c.weightx = 1.0;
            c.fill = GridBagConstraints.BOTH;
            listaUsuarios.add(nombre, c);

            c.gridx = 1;
            c.weightx = 0.0;
            c.fill = GridBagConstraints.VERTICAL;
            listaUsuarios.add(btnEnviar, c);

            c.gridy++;
        }

        // Mantiene la tabla pegada en la parte superior del JScrollPane
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1.0;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        listaUsuarios.add(Box.createGlue(), c);

        listaUsuarios.revalidate();
        listaUsuarios.repaint();
    }

    private void enviarSolicitud(Fila usuario, JButton boton) {
        ConexionChat sesion = conexion;
        if (sesion == null) {
            JOptionPane.showMessageDialog(this,
                    "Inicia sesión para poder enviar una solicitud de amistad.");
            return;
        }
        if (ocupado) {
            return;
        }

        ocupado = true;
        actualizarControles();
        estado.setText("Enviando solicitud a " + usuario.titulo() + "…");

        new SwingWorker<Respuesta, Void>() {
            @Override
            protected Respuesta doInBackground() throws IOException {
                return sesion.pedir("SOLICITAR", String.valueOf(usuario.id()));
            }

            @Override
            protected void done() {
                ocupado = false;
                if (sesion == conexion) {
                    try {
                        Respuesta respuesta = get();
                        estado.setText(respuesta.aviso());
                        JOptionPane.showMessageDialog(EnviarSolicitud.this, respuesta.aviso());
                        if (respuesta.correcta()) {
                            solicitudesEnviadas.add(usuario.id());
                            boton.setText("ENVIADA");
                            boton.setBackground(Color.LIGHT_GRAY);
                            boton.setEnabled(false);
                        }
                    } catch (InterruptedException error) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException error) {
                        conexion = null;
                        estado.setText("Se perdió la conexión. Vuelve a iniciar sesión.");
                        JOptionPane.showMessageDialog(EnviarSolicitud.this,
                                "Se perdió la conexión con el servidor. Vuelve a iniciar sesión.");
                    }
                }
                actualizarControles();
            }
        }.execute();
    }

    private void actualizarControles() {
        for (JButton boton : botonesEnviar) {
            if (!"ENVIADA".equals(boton.getText())) {
                boton.setEnabled(!ocupado);
            }
        }
    }

    /** Si el constructor sin parámetros fue usado, busca el CardLayout padre para volver a PANEL_PRINCIPAL. */
    private void irAlPanelPrincipal() {
        java.awt.Container padre = getParent();
        if (padre != null && padre.getLayout() instanceof java.awt.CardLayout cardLayout) {
            cardLayout.show(padre, "PANEL_PRINCIPAL");
        }
    }
}
