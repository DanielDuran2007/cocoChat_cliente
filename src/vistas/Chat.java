package vistas;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.*;

public class Chat extends JPanel {

    static final Color CREAM = new Color(0xfeecd2), WINE = new Color(0x490b1a),
            NAVY = new Color(0x142841), SLATE = new Color(0x798da6), TINT = new Color(0xd3d6d6);

    private final JLabel titulo = new JLabel("Chat", SwingConstants.CENTER);
    private final JLabel nombre = dato(), edad = dato(), amigo = dato(), activo = dato();
    private final JPanel mensajes = new JPanel();
    private final JScrollPane scroll;
    private final JTextField txt = new JTextField();
    private Runnable alRegresar;
    private Consumer<String> alEnviar;

    public Chat() {
        setLayout(new BorderLayout(0, 10));
        setBackground(CREAM);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        // Encabezado
        JButton btnRegresar = boton("Regresar", SLATE, NAVY), btnEnviar = boton("Enviar", WINE, CREAM);
        titulo.setFont(new Font("SansSerif", Font.BOLD, 24));
        titulo.setForeground(WINE);
        JPanel arriba = new JPanel(new BorderLayout());
        arriba.setOpaque(false);
        arriba.add(btnRegresar, BorderLayout.WEST);
        arriba.add(titulo);
        arriba.add(Box.createRigidArea(new Dimension(90, 1)), BorderLayout.EAST);
        add(arriba, BorderLayout.NORTH);

        // Datos del usuario (izquierda)
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(NAVY);
        info.setBorder(new EmptyBorder(12, 10, 12, 10));
        info.setPreferredSize(new Dimension(170, 0));
        for (JLabel l : new JLabel[]{etq("Datos del usuario"), nombre, edad,
                etq("¿Es amigo?"), amigo, etq("¿Está activo?"), activo}) {
            info.add(l);
            info.add(Box.createVerticalStrut(8));
        }
        add(info, BorderLayout.WEST);

        // Mensajes + campo de texto (derecha)
        mensajes.setLayout(new BoxLayout(mensajes, BoxLayout.Y_AXIS));
        mensajes.setOpaque(false);
        mensajes.setBorder(new EmptyBorder(10, 10, 10, 10));
        JPanel cont = new JPanel(new BorderLayout());
        cont.setBackground(TINT);
        cont.add(mensajes, BorderLayout.NORTH);
        scroll = new JScrollPane(cont);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(TINT);

        txt.setBackground(CREAM);
        txt.setBorder(new CompoundBorder(new LineBorder(SLATE, 2, true), new EmptyBorder(4, 8, 4, 8)));
        txt.setPreferredSize(new Dimension(100, 38));
        JPanel entrada = new JPanel(new BorderLayout(8, 0));
        entrada.setOpaque(false);
        entrada.add(txt);
        entrada.add(btnEnviar, BorderLayout.EAST);
        JPanel der = new JPanel(new BorderLayout(0, 8));
        der.setOpaque(false);
        der.add(scroll);
        der.add(entrada, BorderLayout.SOUTH);
        add(der);

        btnRegresar.addActionListener(e -> { if (alRegresar != null) alRegresar.run(); });
        btnEnviar.addActionListener(e -> enviar());
        txt.addActionListener(e -> enviar());
    }

    // ---------- Metodos publicos ----------

    public void setAccionRegresar(Runnable accion) { alRegresar = accion; }

    public void setAccionEnviar(Consumer<String> accion) { alEnviar = accion; }

    /** Abre el chat vacio con un usuario y llena sus datos. */
    public void abrirChat(String nom, String ed, boolean esAmigo, boolean estaActivo) {
        titulo.setText("Chat con " + nom);
        nombre.setText(nom);
        edad.setText(ed);
        setEsAmigo(esAmigo);
        setActivo(estaActivo);
        txt.setText("");
        limpiar();
    }

    public void setActivo(boolean v) { activo.setText(v ? "SÍ" : "NO"); }

    public void setEsAmigo(boolean v) { amigo.setText(v ? "SÍ" : "NO"); }

    public void limpiar() {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(this::limpiar); return; }
        mensajes.removeAll();
        mensajes.revalidate();
        mensajes.repaint();
    }

    /** mio = true: burbuja vino a la derecha. mio = false: burbuja crema a la izquierda. */
    public void agregarMensaje(String texto, boolean mio) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> agregarMensaje(texto, mio));
            return;
        }
        String s = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        JLabel burbuja = new JLabel("<html>" + (texto.length() > 28
                ? "<body style='width:220px'>" + s + "</body>" : s) + "</html>") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        burbuja.setOpaque(false);
        burbuja.setBackground(mio ? WINE : CREAM);
        burbuja.setForeground(mio ? CREAM : NAVY);
        burbuja.setBorder(new EmptyBorder(8, 12, 8, 12));

        JPanel fila = new JPanel(new FlowLayout(mio ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        fila.setOpaque(false);
        fila.setBorder(new EmptyBorder(3, 0, 3, 0));
        fila.add(burbuja);
        mensajes.add(fila);
        mensajes.revalidate();
        mensajes.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar b = scroll.getVerticalScrollBar();
            b.setValue(b.getMaximum());
        });
    }

    // ---------- Internos ----------

    private void enviar() {
        String t = txt.getText().trim();
        if (t.isEmpty()) return;
        agregarMensaje(t, true);
        txt.setText("");
        if (alEnviar != null) alEnviar.accept(t);
    }

    private static JLabel etq(String t) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(CREAM);
        l.setAlignmentX(0.5f);
        return l;
    }

    private static JLabel dato() {
        JLabel l = new JLabel(" ", SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBackground(CREAM);
        l.setForeground(NAVY);
        l.setBorder(new EmptyBorder(6, 6, 6, 6));
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        l.setAlignmentX(0.5f);
        return l;
    }

    private static JButton boton(String t, Color fondo, Color letra) {
        JButton b = new JButton(t);
        b.setBackground(fondo);
        b.setForeground(letra);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBorder(new EmptyBorder(10, 16, 10, 16));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }
}