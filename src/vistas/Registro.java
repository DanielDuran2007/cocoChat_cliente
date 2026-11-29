package vistas;

// Aqui va el formulario de registro
import cocochat_cliente.ConexionChat;
import cocochat_cliente.ConfiguracionServidor;
import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import protocolo.Protocolo.Respuesta;

public class Registro extends JPanel {

    private JTextField txtNombre;
    private JTextField txtApellidos;
    private JTextField txtCorreo;
    private JPasswordField txtContrasena;
    private JPasswordField txtConfirmarContrasena;
    private JButton btnCrearCuenta;
    private final JButton btnRegresar;
    private final Consumer<ConexionChat> abrirPanel;
    private final Runnable abrirLogin;

    public Registro(Runnable volverInicio, Consumer<ConexionChat> abrirPanel, Runnable abrirLogin) {
        this.abrirPanel = abrirPanel;
        this.abrirLogin = abrirLogin;
        
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        setBorder(BorderFactory.createLineBorder(Color.BLACK, 3));

        JPanel formulario = new JPanel(new GridBagLayout());
        formulario.setBackground(Color.WHITE);
        formulario.setBorder(
                BorderFactory.createEmptyBorder(25, 55, 25, 55)
        );

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        // Titulo
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(Color.WHITE);
        cabecera.setBorder(BorderFactory.createEmptyBorder(15, 25, 0, 25));

        btnRegresar = new JButton("REGRESAR");
        btnRegresar.setPreferredSize(new Dimension(150, 52));
        btnRegresar.setBackground(new Color(255, 222, 89));
        btnRegresar.setForeground(Color.BLACK);
        btnRegresar.setFont(new Font("Arial", Font.BOLD, 14));
        btnRegresar.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        btnRegresar.setOpaque(true);

        JLabel titulo = new JLabel("Registro", SwingConstants.CENTER);
        titulo.setFont(new Font("Arial", Font.BOLD, 40));

        cabecera.add(btnRegresar, BorderLayout.WEST);
        cabecera.add(titulo, BorderLayout.CENTER);

        // Reserva a la derecha el mismo ancho que ocupa el botón.
        // Así el título queda centrado respecto a toda la ventana.
        cabecera.add(Box.createHorizontalStrut(150), BorderLayout.EAST);

        add(cabecera, BorderLayout.NORTH);
        formulario.add(titulo, gbc);

        // Nombre
        agregarCampo(formulario, gbc, "Nombre", 1);
        txtNombre = crearCampo();
        agregarEntrada(formulario, gbc, txtNombre, 2);

        // Apellidos
        agregarCampo(formulario, gbc, "Apellidos", 3);
        txtApellidos = crearCampo();
        agregarEntrada(formulario, gbc, txtApellidos, 4);

        // Correo
        agregarCampo(formulario, gbc, "Correo", 5);
        txtCorreo = crearCampo();
        agregarEntrada(formulario, gbc, txtCorreo, 6);

        // Contraseña
        agregarCampo(formulario, gbc, "Contraseña", 7);
        txtContrasena = new JPasswordField();
        configurarCampo(txtContrasena);
        agregarEntrada(formulario, gbc, txtContrasena, 8);

        // Confirmar contraseña
        agregarCampo(formulario, gbc, "Confirmar contraseña", 9);
        txtConfirmarContrasena = new JPasswordField();
        configurarCampo(txtConfirmarContrasena);
        agregarEntrada(formulario, gbc, txtConfirmarContrasena, 10);

        // Boton
        btnCrearCuenta = new JButton("Crear cuenta");
        btnCrearCuenta.setPreferredSize(new Dimension(300, 45));
        btnCrearCuenta.setBackground(Color.BLACK);
        btnCrearCuenta.setForeground(Color.WHITE);
        btnCrearCuenta.setFocusPainted(false);

        gbc.gridy = 11;
        gbc.insets = new Insets(25, 0, 10, 0);
        formulario.add(btnCrearCuenta, gbc);

        add(formulario, BorderLayout.CENTER);

        //ACCIONES
        btnCrearCuenta.addActionListener(e -> validarRegistro());
        btnRegresar.addActionListener(evento -> volverInicio.run());
    }

    private JTextField crearCampo() {
        JTextField campo = new JTextField();
        configurarCampo(campo);
        return campo;
    }

    private void configurarCampo(JTextField campo) {
        campo.setFont(new Font("Arial", Font.PLAIN, 20));
        campo.setPreferredSize(new Dimension(300, 45));

        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK, 2),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)
        ));
    }

    private void agregarCampo(JPanel panel, GridBagConstraints gbc,
            String texto, int fila) {

        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(new Font("Arial", Font.PLAIN, 25));

        gbc.gridy = fila;
        gbc.insets = new Insets(12, 0, 5, 0);

        panel.add(etiqueta, gbc);
    }

    private void agregarEntrada(JPanel panel, GridBagConstraints gbc,
            JTextField campo, int fila) {

        gbc.gridy = fila;
        gbc.insets = new Insets(5, 0, 15, 0);

        panel.add(campo, gbc);
    }

    //Parte lógica
    private void validarRegistro() {
        String nombre = txtNombre.getText().strip();
        String apellidos = txtApellidos.getText().strip();
        String correo = txtCorreo.getText().strip();

        if (nombre.isEmpty() || apellidos.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe tu nombre y apellidos.");
            return;
        }

        if (nombre.length() > 100 || apellidos.length() > 100) {
            JOptionPane.showMessageDialog(this, "El nombre y los apellidos admiten hasta 100 caracteres cada uno.");
            return;
        }

        if (correo.length() > 254 || !correo.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+")) {
            JOptionPane.showMessageDialog(this, "Escribe un correo válido de hasta 254 caracteres.");
            return;
        }

        char[] contrasena = txtContrasena.getPassword();
        char[] confirmacion = txtConfirmarContrasena.getPassword();
        try {
            if (contrasena.length < 8 || contrasena.length > 128) {
                JOptionPane.showMessageDialog(this, "La contraseña debe tener de 8 a 128 caracteres.");
                return;
            }
            if (!Arrays.equals(contrasena, confirmacion)) {
                JOptionPane.showMessageDialog(this, "Las contraseñas no coinciden.");
                return;
            }
            enviarRegistro(nombre, apellidos, correo, new String(contrasena));
        } finally {
            Arrays.fill(contrasena, '\0');
            Arrays.fill(confirmacion, '\0');
        }
    }

    private void enviarRegistro(String nombre, String apellidos, String correo, String contrasena) {
        habilitarFormulario(false);
        new SwingWorker<ResultadoRegistro, Void>() {
            @Override
            protected ResultadoRegistro doInBackground() throws IOException {
                ConexionChat conexion = ConfiguracionServidor.conectar();
                boolean autenticada = false;
                try {
                    Respuesta registro = conexion.pedir("REGISTRAR", nombre, apellidos, correo, contrasena);
                    if (!registro.correcta()) {
                        return new ResultadoRegistro(false, registro.aviso(), null);
                    }

                    try {
                        Respuesta login = conexion.pedir("LOGIN", correo, contrasena);
                        autenticada = login.correcta();
                        return new ResultadoRegistro(true, login.aviso(), autenticada ? conexion : null);
                    } catch (IOException error) {
                        return new ResultadoRegistro(true, "Se perdió la conexión al iniciar sesión.", null);
                    }
                } finally {
                    if (!autenticada) {
                        conexion.close();
                    }
                }
            }

            @Override
            protected void done() {
                try {
                    ResultadoRegistro resultado = get();
                    if (!resultado.cuentaCreada()) {
                        JOptionPane.showMessageDialog(Registro.this, resultado.aviso());
                        return;
                    }

                    limpiarFormulario();
                    if (resultado.sesion() != null) {
                        abrirPanel.accept(resultado.sesion());
                    } else {
                        JOptionPane.showMessageDialog(Registro.this,
                                "La cuenta se creó. Inicia sesión manualmente.\n" + resultado.aviso());
                        abrirLogin.run();
                    }
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException error) {
                    JOptionPane.showMessageDialog(Registro.this,
                            "No se pudo confirmar el registro. Revisa la conexión con el servidor.");
                } finally {
                    habilitarFormulario(true);
                }
            }
        }.execute();
    }

    private void habilitarFormulario(boolean habilitado) {
        btnCrearCuenta.setEnabled(habilitado);
        btnRegresar.setEnabled(habilitado);
        txtNombre.setEditable(habilitado);
        txtApellidos.setEditable(habilitado);
        txtCorreo.setEditable(habilitado);
        txtContrasena.setEditable(habilitado);
        txtConfirmarContrasena.setEditable(habilitado);
    }

    private void limpiarFormulario() {
        txtNombre.setText("");
        txtApellidos.setText("");
        txtCorreo.setText("");
        txtContrasena.setText("");
        txtConfirmarContrasena.setText("");
    }

    private record ResultadoRegistro(boolean cuentaCreada, String aviso, ConexionChat sesion) {}
}
