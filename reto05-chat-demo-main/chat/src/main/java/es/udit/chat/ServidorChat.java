package es.udit.chat;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Punto de entrada del servidor. Su único trabajo: esperar clientes y
 * entregar cada uno a un ManejadorConexion que corre en su propio hilo.
 */
public class ServidorChat {

    private final int puerto;
    // UN solo gestor, COMPARTIDO por todos los hilos.
    private final GestorConversaciones gestor = new GestorConversaciones();

    public ServidorChat(int puerto) {
        this.puerto = puerto;
    }

    public void iniciar() throws IOException {
        // try-with-resources: el ServerSocket se cierra solo al terminar.
        try (ServerSocket servidor = new ServerSocket(puerto)) {
            System.out.println("Servidor de chat escuchando en el puerto " + puerto);

            while (true) {
                // accept() se BLOQUEA hasta que llega un cliente nuevo.
                Socket socket = servidor.accept();
                try {
                    ManejadorConexion manejador = new ManejadorConexion(socket, gestor);
                    // Un hilo nuevo por cliente: así el servidor vuelve YA a
                    // accept() y puede atender al siguiente.
                    new Thread(manejador, "cliente-" + socket.getPort()).start();
                } catch (IOException e) {
                    System.err.println("No se pudo atender al cliente: " + e.getMessage());
                    socket.close();
                }
            }
        }
    }

    public static void main(String[] args) throws IOException {
        int puerto = 8082; // el puerto del chat según docs/acuerdo-tecnico
        if (args.length > 0) {
            puerto = Integer.parseInt(args[0]);
        }
        new ServidorChat(puerto).iniciar();
    }
}