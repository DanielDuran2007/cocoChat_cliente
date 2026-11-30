package vistas;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.*;

public class Chat extends JPanel {

    // Paleta oficial compartida con PanelPrincipal.
    static final Color NARANJA = new Color(255, 146, 77);
    static final Color VERDE = new Color(128, 219, 90);
    static final Color AMARILLO = new Color(255, 221, 89);
    static final Color CIAN = new Color(92, 225, 230);

    private final JLabel nombre = dato(), edad = dato(), amigo = dato(), activo = dato();
    private final JLabel tituloChat = new JLabel("CHAT", SwingConstants.CENTER);
    private final JPanel mensajes = new JPanel();
    private final JScrollPane scroll;
    private final JTextField txt = new JTextField();
    private Runnable alRegresar;
    private Consumer<String> alEnviar;

    public Chat() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(20, 30, 20, 30));

        // Encabezado: REGRESAR + CHAT
        JButton btnRegresar = boton("REGRESAR"), btnEnviar = boton("ENVIAR");
        tituloChat.setFont(new Font("SansSerif", Font.BOLD, 30));
        tituloChat.setForeground(Color.BLACK);
        JPanel arriba = new JPanel(new BorderLayout());
        arriba.setOpaque(false);
        arriba.add(btnRegresar, BorderLayout.WEST);
        arriba.add(tituloChat);
        arriba.add(Box.createRigidArea(new Dimension(btnRegresar.getPreferredSize().width, 1)), BorderLayout.EAST);
        add(arriba, BorderLayout.NORTH);

        // Datos del usuario (izquierda)
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(Color.WHITE);
        info.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 2), new EmptyBorder(14, 14, 14, 14)));
        info.setPreferredSize(new Dimension(240, 0));
        for (JLabel l : new JLabel[]{etq("Datos del usuario"), nombre, edad,
                etq("¿Es amigo?"), amigo, etq("¿Está activo?"), activo}) {
            info.add(l);
            info.add(Box.createVerticalStrut(10));
        }
        add(info, BorderLayout.WEST);
        btnRegresar.setBackground(NARANJA);
        btnEnviar.setBackground(VERDE);

        // Mensajes (derecha)
        mensajes.setLayout(new BoxLayout(mensajes, BoxLayout.Y_AXIS));
        mensajes.setOpaque(false);
        mensajes.setBorder(new EmptyBorder(12, 14, 12, 14));
        JPanel cont = new JPanel(new BorderLayout());
        cont.setBackground(Color.WHITE);
        cont.add(mensajes, BorderLayout.NORTH);
        scroll = new JScrollPane(cont);
        scroll.setBorder(new LineBorder(Color.BLACK, 2));
        scroll.getViewport().setBackground(Color.WHITE);

        // Campo de texto + ENVIAR
        txt.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 2), new EmptyBorder(4, 10, 4, 10)));
        txt.setFont(new Font("SansSerif", Font.PLAIN, 15));
        txt.setPreferredSize(new Dimension(100, 42));
        JPanel entrada = new JPanel(new BorderLayout(10, 0));
        entrada.setOpaque(false);
        entrada.add(txt);
        entrada.add(btnEnviar, BorderLayout.EAST);
        JPanel der = new JPanel(new BorderLayout(0, 10));
        der.setOpaque(false);
        der.add(scroll);
        der.add(entrada, BorderLayout.SOUTH);
        add(der);

        btnRegresar.addActionListener(e -> {
            if (alRegresar != null) alRegresar.run();
            else irAlPanelPrincipal();
        });
        btnEnviar.addActionListener(e -> enviar());
        txt.addActionListener(e -> enviar());
    }

    // ---------- Metodos publicos ----------

    public void setAccionRegresar(Runnable accion) { alRegresar = accion; }

    public void setAccionEnviar(Consumer<String> accion) { alEnviar = accion; }

    /** Abre el chat vacio con un usuario y llena sus datos. */
    public void abrirChat(String nom, String ed, boolean esAmigo, boolean estaActivo) {
        tituloChat.setText("CHAT CON " + nom.toUpperCase());
        nombre.setText(nom);
        edad.setText(ed);
        setEsAmigo(esAmigo);
        setActivo(estaActivo);
        txt.setText("");
        limpiar();
    }

    /** Abre una conversación de grupo desde la lista del panel principal. */
    public void abrirChat(String titulo) {
        tituloChat.setText(titulo == null || titulo.isBlank() ? "CHAT" : titulo.toUpperCase());
        nombre.setText(titulo == null ? "Grupo" : titulo);
        edad.setText("—");
        amigo.setText("—");
        activo.setText("—");
        txt.setText("");
        limpiar();
    }

    public void setActivo(boolean v) { activo.setText(v ? "SÍ" : "NO"); }

    public void setEsAmigo(boolean v) { amigo.setText(v ? "SÍ" : "NO"); }

    public void setEdad(String v) { edad.setText(v); }

    public void limpiar() {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(this::limpiar); return; }
        mensajes.removeAll();
        mensajes.revalidate();
        mensajes.repaint();
    }

    /** mio = true: burbuja a la derecha. mio = false: burbuja a la izquierda. */
    public void agregarMensaje(String texto, boolean mio) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> agregarMensaje(texto, mio));
            return;
        }
        String s = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        JLabel burbuja = new JLabel("<html>" + (texto.length() > 28
                ? "<body style='width:240px'>" + s + "</body>" : s) + "</html>") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(mio ? AMARILLO : CIAN);
                int arco = Math.min(getHeight(), 36);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arco, arco);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        burbuja.setOpaque(false);
        burbuja.setForeground(Color.BLACK);
        burbuja.setFont(new Font("SansSerif", Font.PLAIN, 15));
        burbuja.setBorder(new EmptyBorder(10, 18, 10, 18));

        JPanel fila = new JPanel(new FlowLayout(mio ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        fila.setOpaque(false);
        fila.setBorder(new EmptyBorder(5, 0, 5, 0));
        fila.add(burbuja);
        mensajes.add(fila);
        mensajes.revalidate();
        mensajes.repaint();
        SwingUtilities.invokeLater(() -> {
            mensajes.revalidate();
            mensajes.repaint();
            JScrollBar barra = scroll.getVerticalScrollBar();
            barra.setValue(barra.getMaximum());
        });
    }

    // ---------- Internos ----------

    /** Cambia a la pantalla PANEL_PRINCIPAL del CardLayout donde está este chat. */
    private void irAlPanelPrincipal() {
        Container padre = getParent();
        if (padre != null && padre.getLayout() instanceof CardLayout) {
            ((CardLayout) padre.getLayout()).show(padre, "PANEL_PRINCIPAL");
        }
    }

    private void enviar() {
        String t = txt.getText().trim();
        if (t.isEmpty()) return;
        agregarMensaje(t, true);
        txt.setText("");
        if (alEnviar != null) alEnviar.accept(t);
    }

    private static JLabel etq(String t) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", Font.BOLD, 17));
        l.setAlignmentX(0.5f);
        return l;
    }

    private static JLabel dato() {
        JLabel l = new JLabel(" ", SwingConstants.LEFT);
        l.setFont(new Font("SansSerif", Font.PLAIN, 16));
        l.setOpaque(true);
        l.setBackground(Color.WHITE);
        l.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 2), new EmptyBorder(10, 8, 10, 8)));
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        l.setAlignmentX(0.5f);
        return l;
    }

    private static JButton boton(String t) {
        JButton b = new JButton(t);
        b.setBackground(AMARILLO);
        b.setForeground(Color.BLACK);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 2), new EmptyBorder(12, 30, 12, 30)));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }
}