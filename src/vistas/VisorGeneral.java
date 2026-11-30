package vistas;

import cocochat_cliente.ConexionChat;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.text.DefaultCaret;
import protocolo.Protocolo.Fila;
import protocolo.Protocolo.Respuesta;

/**
 * Visor del todo: muestra las acciones de los usuarios que entrega el servidor.
 *
 * Petición: "VISOR" (sin campos).
 * Respuesta: una Fila por acción, de la más antigua a la más reciente.
 *   titulo = descripción de la acción, detalle = hora (puede ir vacío).
 */
public class VisorGeneral extends JPanel {

    private static final Color AMARILLO = new Color(255, 221, 89);
    private static final int INTERVALO_MS = 3000;
    private static final int ANCHO_REGRESAR = 130;

    private final Runnable volver;
    private final JTextArea areaAcciones = new JTextArea();
    private final JScrollPane scroll = new JScrollPane(areaAcciones,
            JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    private final JLabel estado = new JLabel(" ", SwingConstants.CENTER);
    // Vuelve a consultar el servidor mientras la pantalla está a la vista.
    private final Timer actualizador = new Timer(INTERVALO_MS, e -> cargarAcciones());

    private ConexionChat conexion;
    private boolean cargando;

    public VisorGeneral(Runnable volver) {
        super(new BorderLayout(0, 20));
        this.volver = volver;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(900, 506));
        setBorder(BorderFactory.createEmptyBorder(15, 40, 10, 40));

        add(crearCabecera(), BorderLayout.NORTH);

        areaAcciones.setEditable(false);
        areaAcciones.setLineWrap(true);
        areaAcciones.setWrapStyleWord(true);
        areaAcciones.setFont(new Font("Arial", Font.PLAIN, 18));
        areaAcciones.setForeground(Color.BLACK);
        areaAcciones.setBackground(Color.WHITE);
        areaAcciones.setMargin(new Insets(15, 20, 15, 20));
        ((DefaultCaret) areaAcciones.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);

        scroll.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        add(scroll, BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);

        // CardLayout avisa cuando esta pantalla se muestra o se oculta.
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                actualizador.start();
                cargarAcciones();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                actualizador.stop();
            }
        });
    }

    /** Llámalo después de un LOGIN exitoso, con la misma conexión. */
    public void iniciarSesion(ConexionChat conexionAutenticada) {
        conexion = conexionAutenticada;
        cargando = false;
        areaAcciones.setText("");
        estado.setText(" ");
    }

    private JPanel crearCabecera() {
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);

        JButton btnRegresar = new JButton("REGRESAR");
        btnRegresar.setBackground(AMARILLO);
        btnRegresar.setForeground(Color.BLACK);
        btnRegresar.setFont(new Font("Arial", Font.BOLD, 14));
        btnRegresar.setPreferredSize(new Dimension(ANCHO_REGRESAR, 50));
        btnRegresar.setOpaque(true);
        btnRegresar.setFocusPainted(false);
        btnRegresar.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        btnRegresar.addActionListener(e -> {
            actualizador.stop();
            volver.run();
        });

        JPanel izquierda = new JPanel(new GridBagLayout());
        izquierda.setOpaque(false);
        izquierda.add(btnRegresar);

        JLabel titulo = new JLabel("Visor del todo", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 40));

        cabecera.add(izquierda, BorderLayout.WEST);
        cabecera.add(titulo, BorderLayout.CENTER);
        cabecera.add(Box.createHorizontalStrut(ANCHO_REGRESAR), BorderLayout.EAST);
        return cabecera;
    }

    private void cargarAcciones() {
        ConexionChat sesion = conexion;
        if (sesion == null) {
            actualizador.stop();
            estado.setText("Inicia sesión para ver las acciones.");
            return;
        }
        if (cargando) {
            return;
        }
        cargando = true;

        new SwingWorker<Respuesta, Void>() {
            @Override
            protected Respuesta doInBackground() throws IOException {
                return sesion.pedir("VISOR");
            }

            @Override
            protected void done() {
                // Ignora respuestas de una sesión anterior.
                if (sesion != conexion) {
                    return;
                }
                cargando = false;
                try {
                    Respuesta respuesta = get();
                    if (respuesta.correcta()) {
                        mostrar(respuesta);
                    } else {
                        actualizador.stop();
                        estado.setText(respuesta.aviso());
                    }
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException error) {
                    actualizador.stop();
                    estado.setText("Se perdió la conexión. Vuelve a iniciar sesión.");
                }
            }
        }.execute();
    }

    private void mostrar(Respuesta respuesta) {
        StringBuilder texto = new StringBuilder();
        for (Fila accion : respuesta.filas()) {
            texto.append("• ");
            if (!accion.detalle().isBlank()) {
                texto.append('[').append(FechasChat.ciudadDeMexico(accion.detalle())).append("] ");
            }
            texto.append(accion.titulo()).append('\n');
        }
        String acciones = texto.toString();
        if (!acciones.equals(areaAcciones.getText())) {
            JScrollBar barra = scroll.getVerticalScrollBar();
            int posicion = barra.getValue();
            boolean alFinal = posicion + barra.getVisibleAmount() >= barra.getMaximum();
            areaAcciones.setText(acciones);
            scroll.validate();
            // Sigue las últimas acciones solo si el usuario ya estaba al final.
            barra.setValue(alFinal ? barra.getMaximum() : posicion);
        }
        estado.setText(respuesta.filas().isEmpty() ? "Todavía no hay acciones." : " ");
    }
}
