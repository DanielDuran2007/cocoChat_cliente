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
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

public class LogIn extends JPanel {

    private static final Color COLOR_AMARILLO = new Color(255, 221, 87);
    private static final Color COLOR_VERDE = new Color(126, 217, 87);

    private JButton botonRegresar;
    private JLabel etiquetaTitulo;
    private JLabel etiquetaCorreo;
    private JTextField campoCorreo;
    private JLabel etiquetaContrasena;
    private JPasswordField campoContrasena;
    private JButton botonIniciarSesion;
    private final JButton botonRecuperar = new JButton("Olvidé mi contraseña");

    private static final int MAX_INTENTOS = 3;

    private final Consumer<ConexionChat> abrirPanel;
    private final Runnable volverInicio, irRecuperar;
    private int intentosFallidos = 0;

    public LogIn(Runnable volverInicio, Consumer<ConexionChat> abrirPanel, Runnable irRecuperar) {
        this.abrirPanel = abrirPanel;
        this.volverInicio= volverInicio;
        this.irRecuperar = irRecuperar;
        crearComponentes();
        acomodarComponentes();
    }

    private void crearComponentes() {
        botonRegresar = new JButton("REGRESAR");
        darEstiloBoton(botonRegresar, COLOR_AMARILLO, new Font("Arial", Font.BOLD, 16));
        botonRegresar.setPreferredSize(new Dimension(150, 50));

        etiquetaTitulo = new JLabel("Inicio de sesión", SwingConstants.CENTER);
        etiquetaTitulo.setFont(new Font("Arial", Font.BOLD, 40));

        etiquetaCorreo = new JLabel("Correo");
        etiquetaCorreo.setFont(new Font("Arial", Font.PLAIN, 22));

        campoCorreo = new JTextField();
        darEstiloCampo(campoCorreo);

        etiquetaContrasena = new JLabel("Contraseña");
        etiquetaContrasena.setFont(new Font("Arial", Font.PLAIN, 22));

        campoContrasena = new JPasswordField();
        darEstiloCampo(campoContrasena);

        botonIniciarSesion = new JButton("Iniciar sesión");
        darEstiloBoton(botonIniciarSesion, COLOR_VERDE, new Font("Arial", Font.PLAIN, 20));
        botonIniciarSesion.setPreferredSize(new Dimension(240, 50));
        darEstiloBoton(botonRecuperar, COLOR_AMARILLO, new Font("Arial", Font.PLAIN, 16));
        botonRecuperar.setPreferredSize(new Dimension(240, 42));
        botonRecuperar.addActionListener(e -> {
            reiniciarIntentos();
            campoContrasena.setText("");
            irRecuperar.run();
        });
        
        //FUNCIONAMIENTO DE BOTÓN:
        botonIniciarSesion.addActionListener(e -> iniciarSesion());
        botonRegresar.addActionListener(e -> volverInicio.run());
    }

    private void acomodarComponentes() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // Parte de arriba: botón regresar a la izquierda y título al centro
        JPanel panelSuperior = new JPanel(new BorderLayout());
        panelSuperior.setBackground(Color.WHITE);
        panelSuperior.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panelSuperior.add(botonRegresar, BorderLayout.WEST);
        panelSuperior.add(etiquetaTitulo, BorderLayout.CENTER);
        add(panelSuperior, BorderLayout.NORTH);

        // Parte del centro: formulario
        JPanel panelFormulario = new JPanel(new GridBagLayout());
        panelFormulario.setBackground(Color.WHITE);

        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridx = 0;
        posicion.weightx = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        posicion.insets = new Insets(8, 80, 8, 80);

        posicion.gridy = 0;
        panelFormulario.add(etiquetaCorreo, posicion);

        posicion.gridy = 1;
        panelFormulario.add(campoCorreo, posicion);

        posicion.gridy = 2;
        panelFormulario.add(etiquetaContrasena, posicion);

        posicion.gridy = 3;
        panelFormulario.add(campoContrasena, posicion);

        // El botón de iniciar sesión no se estira, va centrado
        posicion.gridy = 4;
        posicion.fill = GridBagConstraints.NONE;
        posicion.anchor = GridBagConstraints.CENTER;
        posicion.insets = new Insets(25, 80, 8, 80);
        panelFormulario.add(botonIniciarSesion, posicion);
        posicion.gridy = 5;
        posicion.insets = new Insets(0, 80, 8, 80);
        panelFormulario.add(botonRecuperar, posicion);

        add(panelFormulario, BorderLayout.CENTER);
    }

    private void darEstiloBoton(JButton boton, Color colorFondo, Font letra) {
        boton.setBackground(colorFondo);
        boton.setForeground(Color.BLACK);
        boton.setFont(letra);
        boton.setOpaque(true);
        boton.setFocusPainted(false);
        boton.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
    }

    private void darEstiloCampo(JTextField campo) {
        campo.setFont(new Font("Arial", Font.PLAIN, 18));
        campo.setPreferredSize(new Dimension(400, 45));
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.BLACK, 2),
                BorderFactory.createEmptyBorder(0, 8, 0, 8)));
    }

    private void iniciarSesion() {
        String correo = campoCorreo.getText().strip();
        char[] clave = campoContrasena.getPassword();
        String contrasena = new String(clave);
        Arrays.fill(clave, '\0');
        if (correo.isEmpty() || contrasena.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Escribe tu correo y contraseña.");
            return;
        }

        botonIniciarSesion.setEnabled(false);
        botonRecuperar.setEnabled(false);
        botonRegresar.setEnabled(false);
        new SwingWorker<ResultadoLogin, Void>() {
            @Override
            protected ResultadoLogin doInBackground() throws IOException {
                ConexionChat conexion = ConfiguracionServidor.conectar();
                boolean autenticada = false;
                try {
                    var respuesta = conexion.pedir("LOGIN", correo, contrasena);
                    autenticada = respuesta.correcta();
                    return new ResultadoLogin(autenticada ? conexion : null, respuesta.aviso());
                } finally {
                    if (!autenticada) conexion.close();
                }
            }

            @Override
            protected void done() {
                try {
                    ResultadoLogin resultado = get();
                    if (resultado.conexion() != null) {
                        reiniciarIntentos();
                        campoContrasena.setText("");
                        abrirPanel.accept(resultado.conexion());
                    } else if ("Correo o contraseña incorrectos.".equals(resultado.aviso())) {
                        registrarIntentoFallido();
                    } else {
                        JOptionPane.showMessageDialog(LogIn.this, resultado.aviso());
                    }
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException error) {
                    JOptionPane.showMessageDialog(LogIn.this, "No se pudo iniciar sesión. Revisa la conexión con el servidor.");
                } finally {
                    botonIniciarSesion.setEnabled(true);
                    botonRecuperar.setEnabled(true);
                    botonRegresar.setEnabled(true);
                }
            }
        }.execute();
    }

    private record ResultadoLogin(ConexionChat conexion, String aviso) {}

    public void registrarIntentoFallido() {
        intentosFallidos++;
        if (intentosFallidos >= MAX_INTENTOS) {
            intentosFallidos = 0;
            campoContrasena.setText("");
            JOptionPane.showMessageDialog(this,
                    "Te equivocaste 3 veces. Vamos a recuperar tus credenciales.");
            irRecuperar.run();
        } else {
            JOptionPane.showMessageDialog(this, "Datos incorrectos. Intento "
                    + intentosFallidos + " de " + MAX_INTENTOS + ".");
        }
    }

    public void reiniciarIntentos() {
        intentosFallidos = 0;
    }
}
