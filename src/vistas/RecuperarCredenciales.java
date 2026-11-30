package vistas;

import cocochat_cliente.ConexionChat;
import cocochat_cliente.ConfiguracionServidor;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import protocolo.Protocolo.Respuesta;

/**
 * Recuperación de credenciales con los datos de la cuenta.
 *
 * Usa los mismos datos que pide Registro (nombre, apellidos y correo):
 *   Paso 1: el usuario escribe correo, nombre y apellidos.
 *           Petición RECUPERAR_VERIFICAR -> el servidor compara con la BD.
 *   Paso 2: si coinciden, aparece el formulario de nueva contraseña.
 *           Petición RECUPERAR_CAMBIAR -> el servidor actualiza la contraseña.
 */
public class RecuperarCredenciales extends JPanel {

    private static final Color AMARILLO = new Color(255, 221, 87);
    private static final Color VERDE = new Color(126, 217, 87);
    private static final Color NARANJA = new Color(255, 148, 77);

    private final Runnable volverLogin;
    private final Runnable irRegistro;

    private final JTextField campoCorreo = new JTextField();
    private final JTextField campoNombre = new JTextField();
    private final JTextField campoApellidos = new JTextField();
    private final JPasswordField campoNueva = new JPasswordField();
    private final JPasswordField campoConfirmar = new JPasswordField();
    private final JButton btnVerificar = new JButton("Verificar datos");
    private final JButton btnCambiar = new JButton("Cambiar contraseña");
    private final JButton btnRegistro = new JButton("Registrarme de nuevo");
    private final JButton btnRegresar = new JButton("REGRESAR");
    private final JLabel estado = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel panelNueva = new JPanel(new GridBagLayout());

    private boolean verificado;
    private boolean ocupado;

    // Resultado de una petición hecha en segundo plano.
    private record Resultado(boolean correcto, String aviso) {}

    public RecuperarCredenciales(Runnable volverLogin, Runnable irRegistro) {
        super(new BorderLayout(10, 10));
        this.volverLogin = volverLogin;
        this.irRegistro = irRegistro;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(900, 506));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK, 3),
                BorderFactory.createEmptyBorder(10, 40, 10, 40)));

        add(crearCabecera(), BorderLayout.NORTH);
        add(crearFormulario(), BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);

        btnVerificar.addActionListener(e -> verificar());
        btnCambiar.addActionListener(e -> cambiar());
        btnRegistro.addActionListener(e -> { limpiar(); irRegistro.run(); });
        actualizarControles();
    }

    /** Limpia los datos al salir de la pantalla. */
    public void limpiar() {
        campoCorreo.setText("");
        campoNombre.setText("");
        campoApellidos.setText("");
        campoNueva.setText("");
        campoConfirmar.setText("");
        verificado = false;
        estado.setText(" ");
        actualizarControles();
    }

    private JPanel crearCabecera() {
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);

        estilo(btnRegresar, AMARILLO, 14f);
        btnRegresar.setPreferredSize(new Dimension(130, 50));
        btnRegresar.addActionListener(e -> { limpiar(); volverLogin.run(); });

        JLabel titulo = new JLabel("Recuperar credenciales", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 36));

        cabecera.add(btnRegresar, BorderLayout.WEST);
        cabecera.add(titulo, BorderLayout.CENTER);
        cabecera.add(Box.createHorizontalStrut(130), BorderLayout.EAST);
        return cabecera;
    }

    private JPanel crearFormulario() {
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.weightx = 0.5;
        c.insets = new Insets(0, 25, 0, 25);

        // Columna izquierda: datos para verificar identidad
        JPanel izq = new JPanel(new GridBagLayout());
        izq.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(4, 0, 4, 0);
        int fila = 0;
        g.gridy = fila++; izq.add(subtitulo("1. Confirma tus datos"), g);
        g.gridy = fila++; izq.add(etiqueta("Correo"), g);
        g.gridy = fila++; izq.add(campo(campoCorreo), g);
        g.gridy = fila++; izq.add(etiqueta("Nombre"), g);
        g.gridy = fila++; izq.add(campo(campoNombre), g);
        g.gridy = fila++; izq.add(etiqueta("Apellidos"), g);
        g.gridy = fila++; izq.add(campo(campoApellidos), g);
        g.gridy = fila++;
        g.insets = new Insets(14, 0, 4, 0);
        estilo(btnVerificar, VERDE, 18f);
        btnVerificar.setPreferredSize(new Dimension(260, 46));
        izq.add(btnVerificar, g);

        // Columna derecha: nueva contraseña (se habilita al verificar)
        panelNueva.setOpaque(false);
        GridBagConstraints n = new GridBagConstraints();
        n.gridx = 0;
        n.fill = GridBagConstraints.HORIZONTAL;
        n.weightx = 1;
        n.insets = new Insets(4, 0, 4, 0);
        int f2 = 0;
        n.gridy = f2++; panelNueva.add(subtitulo("2. Nueva contraseña"), n);
        n.gridy = f2++; panelNueva.add(etiqueta("Nueva contraseña"), n);
        n.gridy = f2++; panelNueva.add(campo(campoNueva), n);
        n.gridy = f2++; panelNueva.add(etiqueta("Confirmar contraseña"), n);
        n.gridy = f2++; panelNueva.add(campo(campoConfirmar), n);
        n.gridy = f2++;
        n.insets = new Insets(14, 0, 4, 0);
        estilo(btnCambiar, VERDE, 18f);
        btnCambiar.setPreferredSize(new Dimension(260, 46));
        panelNueva.add(btnCambiar, n);
        n.gridy = f2++;
        n.insets = new Insets(4, 0, 4, 0);
        estilo(btnRegistro, NARANJA, 14f);
        btnRegistro.setPreferredSize(new Dimension(260, 40));
        panelNueva.add(btnRegistro, n);

        centro.add(izq, c);
        centro.add(panelNueva, c);
        return centro;
    }

    // ---------- Lógica ----------

    private void verificar() {
        String correo = campoCorreo.getText().strip();
        String nombre = campoNombre.getText().strip();
        String apellidos = campoApellidos.getText().strip();

        if (nombre.isEmpty() || apellidos.isEmpty() || nombre.length() > 100 || apellidos.length() > 100) {
            estado.setText("Escribe tu nombre y apellidos (hasta 100 caracteres cada uno).");
            return;
        }
        if (correo.length() > 254 || !correo.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
            estado.setText("Correo inválido.");
            return;
        }
        enviar("RECUPERAR_VERIFICAR", new String[] {correo, nombre, apellidos}, resultado -> {
            verificado = resultado.correcto();
            estado.setText(resultado.aviso());
            if (verificado) {
                actualizarControles();
                campoNueva.requestFocusInWindow();
            }
        });
    }

    private void cambiar() {
        char[] nueva = campoNueva.getPassword();
        char[] confirmacion = campoConfirmar.getPassword();
        String contrasena;
        try {
            if (nueva.length < 8 || nueva.length > 128) {
                estado.setText("La contraseña debe tener de 8 a 128 caracteres.");
                return;
            }
            if (!Arrays.equals(nueva, confirmacion)) {
                estado.setText("Las contraseñas no coinciden.");
                return;
            }
            contrasena = new String(nueva);
        } finally {
            Arrays.fill(nueva, '\0');
            Arrays.fill(confirmacion, '\0');
        }
        // Se reenvían los datos verificados para que el servidor los vuelva a comprobar.
        enviar("RECUPERAR_CAMBIAR", new String[] {
                campoCorreo.getText().strip(), campoNombre.getText().strip(),
                campoApellidos.getText().strip(), contrasena}, resultado -> {
            estado.setText(resultado.aviso());
            if (resultado.correcto()) {
                javax.swing.JOptionPane.showMessageDialog(this,
                        resultado.aviso());
                limpiar();
                volverLogin.run();
            }
        });
    }

    /**
     * Abre una conexión corta (el usuario todavía no tiene sesión), manda la
     * petición en segundo plano y entrega el resultado en el hilo de Swing.
     */
    private void enviar(String accion, String[] campos, java.util.function.Consumer<Resultado> alTerminar) {
        if (ocupado) {
            return;
        }
        ocupado = true;
        actualizarControles();
        estado.setText("Consultando al servidor…");

        new SwingWorker<Resultado, Void>() {
            @Override
            protected Resultado doInBackground() throws IOException {
                try (ConexionChat conexion = ConfiguracionServidor.conectar()) {
                    Respuesta r = conexion.pedir(accion, campos);
                    return new Resultado(r.correcta(), r.aviso());
                }
            }

            @Override
            protected void done() {
                ocupado = false;
                try {
                    alTerminar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    estado.setText("No se pudo conectar con el servidor.");
                }
                actualizarControles();
            }
        }.execute();
    }

    private void actualizarControles() {
        btnVerificar.setEnabled(!ocupado && !verificado);
        campoCorreo.setEditable(!ocupado && !verificado);
        campoNombre.setEditable(!ocupado && !verificado);
        campoApellidos.setEditable(!ocupado && !verificado);
        campoNueva.setEnabled(verificado && !ocupado);
        campoConfirmar.setEnabled(verificado && !ocupado);
        btnCambiar.setEnabled(verificado && !ocupado);
        btnRegistro.setEnabled(!ocupado);
        btnRegresar.setEnabled(!ocupado);
    }

    // ---------- Estilo (igual que LogIn/Registro) ----------

    private JLabel subtitulo(String texto) {
        JLabel l = new JLabel(texto, SwingConstants.CENTER);
        l.setFont(new Font("Arial", Font.BOLD, 22));
        return l;
    }

    private JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Arial", Font.PLAIN, 18));
        return l;
    }

    private <T extends JTextField> T campo(T campo) {
        campo.setFont(new Font("Arial", Font.PLAIN, 18));
        campo.setPreferredSize(new Dimension(300, 40));
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK, 2),
                BorderFactory.createEmptyBorder(0, 8, 0, 8)));
        return campo;
    }

    private void estilo(JButton boton, Color fondo, float tamano) {
        boton.setBackground(fondo);
        boton.setForeground(Color.BLACK);
        boton.setFont(boton.getFont().deriveFont(Font.BOLD, tamano));
        boton.setOpaque(true);
        boton.setFocusPainted(false);
        boton.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
    }
}
