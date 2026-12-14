package es.udit.chat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Transporte TCP: atiende a UN cliente por un Socket, en su propio hilo.
 * Solo lee líneas y escribe líneas; la lógica del chat está en SesionCliente.
 */
public class ManejadorConexion implements Runnable {

    private final Socket socket;
    private final GestorConversaciones gestor;
    private final BufferedReader entrada; // lo que MANDA el cliente
    private final PrintWriter salida;     // lo que le mandamos al cliente
    private final SesionCliente sesion;   // la lógica, independiente de la red

    public ManejadorConexion(Socket socket, GestorConversaciones gestor) throws IOException {
        this.socket = socket;
        this.gestor = gestor;
        this.entrada = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.salida = new PrintWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        // "this::escribir" = "para escribirle a este cliente, usa mi método escribir"
        this.sesion = new SesionCliente(gestor, this::escribir);
    }

    @Override
    public void run() {
        String hilo = Thread.currentThread().getName();
        System.out.println("[" + hilo + "] cliente conectado");
        try {
            String linea;
            while ((linea = entrada.readLine()) != null) {
                sesion.procesar(linea);
            }
        } catch (IOException e) {
            // Conexión caída de golpe: no es un fallo del servidor.
        } finally {
            gestor.salirDeTodas(sesion);
            cerrar();
            System.out.println("[" + hilo + "] cliente desconectado");
        }
    }

    /** Escribe una línea en el socket. La sincronización la hace SesionCliente.enviar. */
    private void escribir(String json) {
        salida.print(json + "\n"); // un mensaje = una línea
        salida.flush();
        if (salida.checkError()) {
            throw new RuntimeException("No se pudo escribir en el socket");
        }
    }

    private void cerrar() {
        try {
            socket.close();
        } catch (IOException e) {
            // Ya estaba cerrado.
        }
    }
}