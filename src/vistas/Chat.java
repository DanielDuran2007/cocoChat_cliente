package vistas;

import cocochat_cliente.ConexionChat;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.*;
import protocolo.Protocolo;
import protocolo.Protocolo.Fila;
import protocolo.Protocolo.Respuesta;

public class Chat extends JPanel {
    private static final Color NARANJA = new Color(255, 146, 77);
    private static final Color VERDE = new Color(128, 219, 90);
    private static final Color AMARILLO = new Color(255, 221, 89);
    private static final Color CIAN = new Color(92, 225, 230);

    private final boolean grupal;
    private final Runnable volver;
    private final JLabel correo = dato();
    private final JLabel nombre = dato();
    private final JLabel amigo = dato();
    private final JLabel activo = dato();
    private final JLabel titulo = etiqueta("Chat");
    private final JLabel estado = new JLabel(" ");
    private final DefaultListModel<String> conectados = new DefaultListModel<>();
    private final JPanel mensajes = new JPanel();
    private final JScrollPane scroll;
    private final JTextField texto = new JTextField();
    private final JButton enviar = boton("ENVIAR", VERDE);
    private final JButton regresar = boton("REGRESAR", NARANJA);
    private final JButton actualizar = boton("ACTUALIZAR", AMARILLO);
    private final JButton invitar = boton("INVITAR", CIAN);
    private final Timer refresco = new Timer(5000, e -> cargar(null));

    private ConexionChat sesion;
    private Fila destino;
    private boolean puedeEnviar;
    private boolean esAdministrador;
    private boolean saliendo;
    private List<Fila> historialMostrado = List.of();
    private SwingWorker<?, Void> tarea;

    private record Vista(Respuesta envio, Respuesta historial, Respuesta datos) {}

    public Chat(boolean grupal, Runnable volver) {
        super(new BorderLayout(14, 14));
        this.grupal = grupal;
        this.volver = volver;
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(20, 30, 20, 30));

        titulo.setHorizontalAlignment(SwingConstants.CENTER);
        titulo.setFont(titulo.getFont().deriveFont(28f));
        JPanel arriba = new JPanel(new BorderLayout(10, 0));
        arriba.setOpaque(false);
        arriba.add(regresar, BorderLayout.WEST);
        arriba.add(titulo, BorderLayout.CENTER);
        arriba.add(actualizar, BorderLayout.EAST);
        add(arriba, BorderLayout.NORTH);
        add(grupal ? participantes() : datosContacto(), grupal ? BorderLayout.EAST : BorderLayout.WEST);

        mensajes.setLayout(new BoxLayout(mensajes, BoxLayout.Y_AXIS));
        mensajes.setOpaque(false);
        mensajes.setBorder(new EmptyBorder(8, 12, 8, 12));
        JPanel contenido = new JPanel(new BorderLayout());
        contenido.setBackground(Color.WHITE);
        contenido.add(mensajes, BorderLayout.NORTH);
        scroll = new JScrollPane(contenido, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(new LineBorder(Color.BLACK, 2));
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);

        texto.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 2), new EmptyBorder(4, 10, 4, 10)));
        JPanel entrada = new JPanel(new BorderLayout(10, 0));
        entrada.setOpaque(false);
        entrada.add(texto, BorderLayout.CENTER);
        entrada.add(enviar, BorderLayout.EAST);
        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        pie.add(entrada, BorderLayout.CENTER);
        pie.add(estado, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);

        regresar.addActionListener(e -> salir());
        actualizar.addActionListener(e -> cargar(null));
        invitar.addActionListener(e -> elegirInvitado());
        enviar.addActionListener(e -> enviarMensaje());
        texto.addActionListener(e -> enviarMensaje());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent evento) {
                refresco.start();
                cargar(null);
            }

            @Override
            public void componentHidden(ComponentEvent evento) {
                refresco.stop();
            }
        });
        actualizarControles();
    }

    public void iniciarSesion(ConexionChat conexion) {
        sesion = conexion;
    }

    public void abrir(Fila contacto) {
        destino = contacto;
        tarea = null;
        saliendo = false;
        esAdministrador = false;
        puedeEnviar = false;
        titulo.setText(contacto.titulo());
        correo.setText(contacto.detalle());
        nombre.setText(contacto.titulo());
        amigo.setText("—");
        activo.setText("—");
        texto.setText("");
        estado.setText("Cargando conversación…");
        conectados.clear();
        mostrarHistorial(List.of());
        actualizarControles();
    }

    private JPanel datosContacto() {
        JPanel panel = lateral();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (JLabel dato : new JLabel[]{etiqueta("Correo"), correo, etiqueta("Nombre completo"), nombre,
                etiqueta("¿Es amigo?"), amigo, etiqueta("¿Está activo?"), activo}) {
            panel.add(dato);
            panel.add(Box.createVerticalStrut(8));
        }
        return panel;
    }

    private JPanel participantes() {
        JPanel panel = lateral();
        panel.setLayout(new BorderLayout(0, 8));
        panel.add(etiqueta("Miembros conectados"), BorderLayout.NORTH);
        JList<String> lista = new JList<>(conectados);
        lista.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> origen, Object valor, int indice,
                    boolean seleccionado, boolean foco) {
                putClientProperty("html.disable", Boolean.TRUE);
                return super.getListCellRendererComponent(origen, valor, indice, seleccionado, foco);
            }
        });
        panel.add(new JScrollPane(lista), BorderLayout.CENTER);
        panel.add(invitar, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel lateral() {
        JPanel panel = new JPanel();
        panel.setBackground(Color.WHITE);
        panel.setPreferredSize(new Dimension(225, 0));
        panel.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 2), new EmptyBorder(10, 10, 10, 10)));
        return panel;
    }

    private void enviarMensaje() {
        if (!puedeEnviar || tarea != null) return;
        String mensaje = texto.getText().strip();
        if (mensaje.isEmpty()) return;
        if (mensaje.length() > Protocolo.MAX_MENSAJE) {
            estado.setText("El mensaje admite hasta " + Protocolo.MAX_MENSAJE + " caracteres.");
            return;
        }
        cargar(mensaje);
    }

    private void cargar(String mensaje) {
        if (saliendo) return;
        ejecutar((conexion, id) -> {
            Respuesta envio = mensaje == null ? null
                    : conexion.pedir(grupal ? "ENVIAR_GRUPO" : "ENVIAR_PRIVADO", id, mensaje);
            Respuesta historial = conexion.pedir(grupal ? "HISTORIAL_GRUPO" : "HISTORIAL_PRIVADO", id);
            Respuesta datos = conexion.pedir(grupal ? "MIEMBROS_EN_LINEA" : "ESTADO_PRIVADO", id);
            return new Vista(envio, historial, datos);
        }, vista -> {
            if (vista.envio() != null && vista.envio().correcta() && mensaje.equals(texto.getText().strip())) {
                texto.setText("");
            }
            aplicarDatos(vista.datos());
            mostrarHistorial((!grupal || puedeEnviar) && vista.historial().correcta()
                    ? vista.historial().filas() : List.of());
            if (vista.envio() != null && !vista.envio().correcta()) estado.setText(vista.envio().aviso());
            else if (!vista.historial().correcta()) estado.setText(vista.historial().aviso());
            else if (!vista.datos().correcta()) estado.setText(vista.datos().aviso());
            else if (!puedeEnviar) estado.setText(grupal ? "Ya no eres miembro del grupo." : "El usuario está desconectado.");
            else estado.setText(vista.historial().filas().isEmpty() ? "Aún no hay mensajes." : " ");
        });
    }

    private void salir() {
        if (grupal || destino == null) {
            volver.run();
            return;
        }
        saliendo = true;
        refresco.stop();
        actualizarControles();
        if (tarea == null) cerrarChatPrivado();
    }

    private void cerrarChatPrivado() {
        ConexionChat conexion = sesion;
        String id = Integer.toString(destino.id());
        estado.setText("Cerrando conversación…");
        new SwingWorker<Respuesta, Void>() {
            @Override
            protected Respuesta doInBackground() throws IOException {
                if (conexion == null) throw new IOException();
                return conexion.pedir("SALIR_CHAT_PRIVADO", id);
            }

            @Override
            protected void done() {
                try {
                    Respuesta respuesta = get();
                    if (!respuesta.correcta()) JOptionPane.showMessageDialog(Chat.this, respuesta.aviso());
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException error) {
                    JOptionPane.showMessageDialog(Chat.this, "No se pudo confirmar el cierre del chat.");
                } finally {
                    mostrarHistorial(List.of());
                    volver.run();
                }
            }
        }.execute();
    }

    private void aplicarDatos(Respuesta datos) {
        if (grupal) {
            puedeEnviar = datos.correcta() && datos.filas().stream().anyMatch(f -> f.id() == sesion.usuarioId());
            esAdministrador = datos.correcta() && datos.filas().stream()
                    .anyMatch(f -> f.id() == sesion.usuarioId() && "Administrador".equals(f.detalle()));
            List<String> nombres = datos.filas().stream().map(Fila::titulo).toList();
            if (!Collections.list(conectados.elements()).equals(nombres)) {
                conectados.clear();
                conectados.addAll(nombres);
            }
        } else if (datos.correcta() && !datos.filas().isEmpty()) {
            Fila contacto = datos.filas().getFirst();
            correo.setText(contacto.detalle());
            correo.setToolTipText("Correo: " + contacto.detalle());
            nombre.setText(contacto.titulo());
            nombre.setToolTipText("Nombre completo: " + contacto.titulo());
            boolean esAmigo = datos.aviso().startsWith("AMIGO_");
            boolean enLinea = datos.aviso().endsWith("_EN_LINEA");
            amigo.setText(esAmigo ? "SÍ" : "NO");
            activo.setText(enLinea ? "SÍ" : "NO");
            puedeEnviar = esAmigo || enLinea;
        } else {
            puedeEnviar = false;
        }
    }

    private void elegirInvitado() {
        if (!esAdministrador) return;
        ejecutar((conexion, id) -> conexion.pedir("CANDIDATOS_GRUPO", id), respuesta -> {
            if (!respuesta.correcta() || respuesta.filas().isEmpty()) {
                estado.setText(respuesta.correcta() ? "No hay usuarios disponibles para invitar." : respuesta.aviso());
                return;
            }
            JComboBox<Fila> usuarios = new JComboBox<>(respuesta.filas().toArray(Fila[]::new));
            usuarios.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                        boolean seleccionado, boolean foco) {
                    putClientProperty("html.disable", Boolean.TRUE);
                    return super.getListCellRendererComponent(lista,
                            valor instanceof Fila f ? f.titulo() + " (" + f.detalle() + ")" : valor,
                            indice, seleccionado, foco);
                }
            });
            if (JOptionPane.showConfirmDialog(this, usuarios, "Invitar a un usuario",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION
                    && usuarios.getSelectedItem() instanceof Fila invitado) {
                ejecutar((conexion, id) -> conexion.pedir("INVITAR_GRUPO", id, Integer.toString(invitado.id())),
                        aviso -> JOptionPane.showMessageDialog(this, aviso.aviso()));
            }
        });
    }

    @FunctionalInterface
    private interface Peticion<T> {
        T ejecutar(ConexionChat conexion, String id) throws IOException;
    }

    private <T> void ejecutar(Peticion<T> peticion, Consumer<T> recibir) {
        if (sesion == null || destino == null || tarea != null) return;
        ConexionChat conexion = sesion;
        String id = Integer.toString(destino.id());
        var worker = new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws IOException {
                return peticion.ejecutar(conexion, id);
            }

            @Override
            protected void done() {
                if (tarea != this) return;
                tarea = null;
                try {
                    // Pausa el refresco durante un diálogo que abra el resultado.
                    refresco.stop();
                    recibir.accept(get());
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException error) {
                    sesion = null;
                    puedeEnviar = false;
                    esAdministrador = false;
                    conectados.clear();
                    estado.setText("Se perdió la conexión. Vuelve a iniciar sesión.");
                } finally {
                    if (saliendo) cerrarChatPrivado();
                    else if (isShowing() && sesion != null) refresco.start();
                    actualizarControles();
                }
            }
        };
        tarea = worker;
        actualizarControles();
        worker.execute();
    }

    private void actualizarControles() {
        boolean disponible = !saliendo && sesion != null && destino != null && tarea == null;
        regresar.setEnabled(!saliendo);
        actualizar.setEnabled(disponible);
        enviar.setEnabled(disponible && puedeEnviar);
        texto.setEditable(!saliendo && puedeEnviar && sesion != null);
        invitar.setEnabled(disponible && esAdministrador);
    }

    private void mostrarHistorial(List<Fila> historial) {
        if (historial.equals(historialMostrado)) return;
        historialMostrado = List.copyOf(historial);
        mensajes.removeAll();
        for (Fila fila : historial) {
            String[] partes = fila.detalle().split(" \\| ", 3);
            if (partes.length != 3) continue;
            boolean propio = sesion != null && partes[0].equals(Integer.toString(sesion.usuarioId()));
            agregarMensaje(partes[2], fila.titulo() + " · " + FechasChat.ciudadDeMexico(partes[1]), propio);
        }
        mensajes.revalidate();
        mensajes.repaint();
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum()));
    }

    private void agregarMensaje(String contenido, String firma, boolean propio) {
        JTextArea burbuja = new JTextArea(contenido, 0, 25);
        burbuja.setLineWrap(true);
        burbuja.setWrapStyleWord(true);
        burbuja.setEditable(false);
        burbuja.setBackground(propio ? AMARILLO : CIAN);
        burbuja.setFont(new Font("SansSerif", Font.PLAIN, 15));
        burbuja.setBorder(new EmptyBorder(8, 12, 8, 12));
        int ancho = Math.min(330, burbuja.getPreferredSize().width);
        burbuja.setSize(ancho, Short.MAX_VALUE);
        burbuja.setPreferredSize(new Dimension(ancho, burbuja.getPreferredSize().height));

        JLabel meta = new JLabel(firma);
        meta.putClientProperty("html.disable", Boolean.TRUE);
        meta.setFont(meta.getFont().deriveFont(11f));
        JPanel bloque = new JPanel(new BorderLayout(0, 3));
        bloque.setOpaque(false);
        bloque.add(burbuja, BorderLayout.CENTER);
        bloque.add(meta, BorderLayout.SOUTH);
        JPanel fila = new JPanel(new FlowLayout(propio ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        fila.setOpaque(false);
        fila.setBorder(new EmptyBorder(4, 0, 4, 0));
        fila.add(bloque);
        mensajes.add(fila);
    }

    private static JLabel etiqueta(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.putClientProperty("html.disable", Boolean.TRUE);
        etiqueta.setFont(new Font("SansSerif", Font.BOLD, 16));
        return etiqueta;
    }

    private static JLabel dato() {
        JLabel campo = new JLabel(" ");
        campo.putClientProperty("html.disable", Boolean.TRUE);
        campo.setBorder(new CompoundBorder(new LineBorder(Color.BLACK), new EmptyBorder(7, 6, 7, 6)));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return campo;
    }

    private static JButton boton(String texto, Color color) {
        JButton boton = new JButton(texto);
        boton.setBackground(color);
        boton.setOpaque(true);
        boton.setFont(new Font("SansSerif", Font.BOLD, 13));
        boton.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 2), new EmptyBorder(9, 14, 9, 14)));
        return boton;
    }
}
