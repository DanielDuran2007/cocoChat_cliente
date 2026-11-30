package cocochat_cliente;

//importación de herramientas de diseño:
import java.awt.CardLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Consumer;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
//importacion de vistas
import vistas.Chat;
import vistas.CrearGrupo;
import vistas.EnviarSolicitud;
import vistas.Inicio;
import vistas.LogIn;
import vistas.PanelPrincipal;
import vistas.RecuperarCredenciales;
import vistas.Registro;
import vistas.Solicitudes;
import vistas.VisorGeneral;

public class CocoChat_cliente {
    
        public static void main(String[] args) {
        
        // Swing crea y modifica sus ventanas en el hilo de eventos.
        SwingUtilities.invokeLater(CocoChat_cliente::mostrarVentana);
    }

    private static void mostrarVentana() {
        //Crea la vetnaan principal titulada COCO-CHAT EQUIPO 2
        JFrame ventana = new JFrame("COCO-CHAT EQUIPO 2");
        ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); //cierra al terminar el programa

        // CardLayout apila los paneles y muestra uno a la vez por su nombre.
        CardLayout paginas = new CardLayout();
        JPanel contenido = new JPanel(paginas);
        
        //se crean los ocho paneles:
        contenido.add(new Inicio(()-> paginas.show(contenido, "REGISTRO"),
                () -> paginas.show(contenido, "LOGIN")
            ),"INICIO");
        
        contenido.add(new RecuperarCredenciales(
                () -> paginas.show(contenido, "LOGIN"),
                () -> paginas.show(contenido, "REGISTRO")
            ), "RECUPERAR");
        
        
        PanelPrincipal panelPrincipal = new PanelPrincipal();
        Runnable volverAlPanel = () -> {
            panelPrincipal.actualizarListas();
            paginas.show(contenido, "PANEL_PRINCIPAL");
        };
        Chat chatIndividual = new Chat(false, volverAlPanel);
        Chat chatGrupal = new Chat(true, volverAlPanel);
        panelPrincipal.configurarNavegacion(
                pantalla -> paginas.show(contenido, pantalla),
                (destino, esGrupo) -> {
                    (esGrupo ? chatGrupal : chatIndividual).abrir(destino);
                    paginas.show(contenido, esGrupo ? "CHAT_GRUPAL" : "CHAT_INDIVIDUAL");
                });
        contenido.add(panelPrincipal, "PANEL_PRINCIPAL");
        Solicitudes solicitudes = new Solicitudes(volverAlPanel);
        contenido.add(solicitudes, "SOLICITUDES");
        contenido.add(chatIndividual, "CHAT_INDIVIDUAL");
        contenido.add(chatGrupal, "CHAT_GRUPAL");
        EnviarSolicitud enviarSolicitud = new EnviarSolicitud(volverAlPanel);
        contenido.add(enviarSolicitud, "ENVIAR_SOLICITUD");
        CrearGrupo crearGrupo = new CrearGrupo(
                () -> paginas.show(contenido, "PANEL_PRINCIPAL"),
                () -> {
                    panelPrincipal.actualizarListas();
                    paginas.show(contenido, "PANEL_PRINCIPAL");
                });
        contenido.add(crearGrupo, "CREAR_GRUPO");
        VisorGeneral visor = new VisorGeneral(
                () -> paginas.show(contenido, "PANEL_PRINCIPAL"));
        contenido.add(visor, "VISOR_GENERAL");

        Consumer<ConexionChat> abrirSesion = conexion -> {
            ventana.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent evento) {
                    conexion.close();
                }
            });
            panelPrincipal.iniciarSesion(conexion);
            chatIndividual.iniciarSesion(conexion);
            chatGrupal.iniciarSesion(conexion);
            solicitudes.iniciarSesion(conexion);
            enviarSolicitud.iniciarSesion(conexion);
            crearGrupo.iniciarSesion(conexion);
            visor.iniciarSesion(conexion);
            paginas.show(contenido, "PANEL_PRINCIPAL");
        };
        contenido.add(new LogIn(
                () -> paginas.show(contenido, "INICIO"),
                abrirSesion,
                () -> paginas.show(contenido, "RECUPERAR")), "LOGIN");
        contenido.add(new Registro(
                () -> paginas.show(contenido, "INICIO"),
                abrirSesion,
                () -> paginas.show(contenido, "LOGIN")), "REGISTRO");

        paginas.show(contenido, "INICIO");

        ventana.setContentPane(contenido);
        ventana.pack();
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }
    
}
