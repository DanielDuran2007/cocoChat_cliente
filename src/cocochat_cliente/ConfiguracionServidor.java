package cocochat_cliente;

import java.io.IOException;
import protocolo.Protocolo;

// Aqui se concentran los datos que necesita el cliente para abrir el socket
public final class ConfiguracionServidor {

    // Cambia esta IP si el servidor Java se ejecuta en otra computadora.
    // 127.0.0.1 apunta a la misma computadora donde corre el cliente.
    public static final String IP_SERVIDOR = "127.0.0.1";

    // Protocolo.PUERTO vale 5050 y debe coincidir con el puerto del servidor Java.
    public static final int PUERTO_SERVIDOR = Protocolo.PUERTO;

    private ConfiguracionServidor() {}

    /** Abre el socket. Llamar desde un hilo de segundo plano. */
    public static ConexionChat conectar() throws IOException {
        String host = System.getProperty("cocochat.servidor.host", IP_SERVIDOR);
        String puerto = System.getProperty("cocochat.servidor.puerto", Integer.toString(PUERTO_SERVIDOR));
        int numero;
        try {
            numero = Integer.parseInt(puerto);
        } catch (NumberFormatException error) {
            throw new IOException("El puerto del servidor debe ser un número.", error);
        }
        if (host.isBlank() || numero < 1 || numero > 65535) {
            throw new IOException("Revisa la dirección y el puerto del servidor.");
        }
        return new ConexionChat(host, numero);
    }
}
