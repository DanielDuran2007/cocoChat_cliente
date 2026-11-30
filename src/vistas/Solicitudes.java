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
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import protocolo.Protocolo.Fila;
import protocolo.Protocolo.Respuesta;

/**
 * Interfaz gráfica de la pantalla "Solicitudes".
 * Muestra las columnas de "Solicitudes de amistad" e "Invitaciones de grupo".
 */
public class Solicitudes extends JPanel {

    private static final Color AMARILLO = new Color(255, 221, 89);
    private static final Color VERDE = new Color(128, 219, 90);
    private static final Color ROJO = new Color(255, 59, 48);

    private static final int ALTO_FILA = 50;
    private static final int ANCHO_BOTON_ACCION = 96;
    private static final int ANCHO_BOTON_REGRESAR = 150;

    private final Runnable volver;
    private final JPanel listaAmistad = new JPanel(new GridBagLayout());
    private final JPanel listaGrupos = new JPanel(new GridBagLayout());
    private final JLabel estado = new JLabel(" ");
    private final JButton actualizar = new JButton("Actualizar");
    private final List<JButton> acciones = new ArrayList<>();
    private ConexionChat conexion;
    private SwingWorker<Listas, Void> consulta;

    private record Listas(Respuesta amistad, Respuesta grupos, Respuesta cambio) {}

    public Solicitudes(Runnable volver) {
        super(new BorderLayout(0, 18));
        this.volver = volver != null ? volver : () -> {};

        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(900, 506));
        setBorder(BorderFactory.createEmptyBorder(18, 40, 22, 40));

        add(crearCabecera(), BorderLayout.NORTH);
        add(crearContenido(), BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(8, 0));
        pie.add(estado, BorderLayout.CENTER);
        pie.add(actualizar, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);
        actualizar.setEnabled(false);
        actualizar.addActionListener(e -> cargar(null, 0));
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent evento) {
                cargar(null, 0);
            }
        });
    }

    public void iniciarSesion(ConexionChat sesion) {
        conexion = sesion;
        consulta = null;
        acciones.clear();
        llenarLista(listaAmistad, List.of(), false);
        llenarLista(listaGrupos, List.of(), true);
        actualizarControles();
        cargar(null, 0);
    }

    private JPanel crearCabecera() {
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);

        JButton btnRegresar = new JButton("REGRESAR");
        btnRegresar.setBackground(AMARILLO);
        btnRegresar.setForeground(Color.BLACK);
        btnRegresar.setFont(new Font("Arial", Font.BOLD, 14));
        btnRegresar.setPreferredSize(new Dimension(ANCHO_BOTON_REGRESAR, 48));
        btnRegresar.setOpaque(true);
        btnRegresar.setContentAreaFilled(true);
        btnRegresar.setFocusPainted(false);
        btnRegresar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnRegresar.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        btnRegresar.addActionListener(e -> volver.run());

        JPanel izquierda = new JPanel(new GridBagLayout());
        izquierda.setOpaque(false);
        izquierda.add(btnRegresar);

        JLabel titulo = new JLabel("Solicitudes", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 42));
        titulo.setForeground(Color.BLACK);

        cabecera.add(izquierda, BorderLayout.WEST);
        cabecera.add(titulo, BorderLayout.CENTER);
        // Equilibra el espacio derecho para centrar el título en toda la ventana
        cabecera.add(Box.createHorizontalStrut(ANCHO_BOTON_REGRESAR), BorderLayout.EAST);

        return cabecera;
    }

    private JPanel crearContenido() {
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.weightx = 0.5;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;

        c.gridx = 0;
        c.insets = new Insets(0, 0, 0, 20);
        centro.add(crearColumna("Solicitudes de amistad", listaAmistad), c);

        c.gridx = 1;
        c.insets = new Insets(0, 20, 0, 0);
        centro.add(crearColumna("Invitaciones de grupo", listaGrupos), c);

        return centro;
    }

    private JPanel crearColumna(String subtituloTexto, JPanel contenedorLista) {
        JPanel columna = new JPanel(new BorderLayout(0, 10));
        columna.setOpaque(false);

        JLabel subtitulo = new JLabel(subtituloTexto, SwingConstants.CENTER);
        subtitulo.setFont(new Font("Arial", Font.BOLD, 22));
        subtitulo.setForeground(Color.BLACK);
        columna.add(subtitulo, BorderLayout.NORTH);

        contenedorLista.setBackground(Color.WHITE);

        JScrollPane scroll = new JScrollPane(contenedorLista, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        columna.add(scroll, BorderLayout.CENTER);

        return columna;
    }

    private void llenarLista(JPanel contenedor, List<Fila> elementos, boolean grupo) {
        contenedor.removeAll();

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;

        for (int i = 0; i < elementos.size(); i++) {
            Fila fila = elementos.get(i);
            int bordeSuperior = (i == 0) ? 2 : 0;

            JLabel etiqueta = new JLabel(fila.titulo());
            etiqueta.putClientProperty("html.disable", Boolean.TRUE);
            etiqueta.setToolTipText("De: " + (grupo ? fila.detalle() : fila.titulo()));
            etiqueta.setFont(new Font("Arial", Font.PLAIN, 18));
            etiqueta.setForeground(Color.BLACK);
            etiqueta.setOpaque(true);
            etiqueta.setBackground(Color.WHITE);
            etiqueta.setPreferredSize(new Dimension(170, ALTO_FILA));
            etiqueta.setMinimumSize(new Dimension(120, ALTO_FILA));
            etiqueta.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(bordeSuperior, 2, 2, 0, Color.BLACK),
                    BorderFactory.createEmptyBorder(0, 8, 0, 8)
            ));

            JButton btnAceptar = crearBotonAccion(
                    "ACEPTAR", VERDE,
                    BorderFactory.createMatteBorder(bordeSuperior, 2, 2, 0, Color.BLACK)
            );
            JButton btnRechazar = crearBotonAccion(
                    "RECHAZAR", ROJO,
                    BorderFactory.createMatteBorder(bordeSuperior, 2, 2, 2, Color.BLACK)
            );

            btnAceptar.addActionListener(e -> cargar(grupo ? "ACEPTAR_INVITACION_GRUPO" : "ACEPTAR", fila.id()));
            btnRechazar.addActionListener(e -> cargar(grupo ? "RECHAZAR_INVITACION_GRUPO" : "RECHAZAR", fila.id()));
            acciones.add(btnAceptar);
            acciones.add(btnRechazar);

            c.gridx = 0;
            c.weightx = 1.0;
            c.fill = GridBagConstraints.BOTH;
            contenedor.add(etiqueta, c);

            c.gridx = 1;
            c.weightx = 0.0;
            c.fill = GridBagConstraints.VERTICAL;
            contenedor.add(btnAceptar, c);

            c.gridx = 2;
            c.weightx = 0.0;
            c.fill = GridBagConstraints.VERTICAL;
            contenedor.add(btnRechazar, c);

            c.gridy++;
        }

        // Mantiene las filas alineadas hacia arriba si hay pocos elementos
        c.gridx = 0;
        c.gridwidth = 3;
        c.weightx = 1.0;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        contenedor.add(Box.createGlue(), c);

        contenedor.revalidate();
        contenedor.repaint();
    }

    private void cargar(String accion, int id) {
        ConexionChat sesion = conexion;
        if (consulta != null || sesion == null) return;

        estado.setText(accion == null ? "Cargando solicitudes…" : "Guardando respuesta…");
        consulta = new SwingWorker<Listas, Void>() {
            @Override
            protected Listas doInBackground() throws IOException {
                Respuesta cambio = accion == null ? null : sesion.pedir(accion, Integer.toString(id));
                return new Listas(sesion.pedir("SOLICITUDES"), sesion.pedir("INVITACIONES_GRUPO"), cambio);
            }

            @Override
            protected void done() {
                if (consulta != this) return;

                consulta = null;
                try {
                    Listas listas = get();
                    mostrarListas(listas.amistad(), listas.grupos());
                    List<String> avisos = new ArrayList<>();
                    if (listas.cambio() != null) avisos.add(listas.cambio().aviso());
                    if (!listas.amistad().correcta()) avisos.add(listas.amistad().aviso());
                    if (!listas.grupos().correcta()) avisos.add(listas.grupos().aviso());
                    estado.setText(avisos.isEmpty()
                            ? acciones.isEmpty() ? "No hay solicitudes pendientes." : "Solicitudes pendientes."
                            : String.join(" | ", avisos));
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    estado.setText("Se interrumpió la consulta.");
                } catch (ExecutionException error) {
                    conexion = null;
                    mostrarListas(Respuesta.ok(""), Respuesta.ok(""));
                    estado.setText("Se perdió la conexión. Vuelve a iniciar sesión.");
                }
                actualizarControles();
            }
        };
        actualizarControles();
        consulta.execute();
    }

    private void mostrarListas(Respuesta amistad, Respuesta grupos) {
        acciones.clear();
        llenarLista(listaAmistad, amistad.correcta() ? amistad.filas() : List.of(), false);
        llenarLista(listaGrupos, grupos.correcta() ? grupos.filas() : List.of(), true);
    }

    private void actualizarControles() {
        boolean disponible = conexion != null && consulta == null;
        actualizar.setEnabled(disponible);
        acciones.forEach(boton -> boton.setEnabled(disponible));
    }

    private JButton crearBotonAccion(String texto, Color fondo, Border borde) {
        JButton boton = new JButton(texto);
        boton.setBackground(fondo);
        boton.setForeground(Color.BLACK);
        boton.setFont(new Font("Arial", Font.PLAIN, 13));
        boton.setPreferredSize(new Dimension(ANCHO_BOTON_ACCION, ALTO_FILA));
        boton.setMinimumSize(new Dimension(ANCHO_BOTON_ACCION, ALTO_FILA));
        boton.setOpaque(true);
        boton.setContentAreaFilled(true);
        boton.setFocusPainted(false);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(borde);
        return boton;
    }
}
