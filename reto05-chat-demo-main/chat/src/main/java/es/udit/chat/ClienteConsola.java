package es.udit.chat;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Cliente de prueba para la terminal. Es lo que más adelante hará la app
 * Flutter, pero en pequeño: abrir la conexión, enviar y escuchar.
 * Uso: ClienteConsola [nombre] [host] [puerto]
 */
public class ClienteConsola {

    public static void main(String[] args) throws IOException {
        String nombre = args.length > 0 ? args[0] : "anonimo";
        String host = args.length > 1 ? args[1] : "localhost";
        int puerto = args.length > 2 ? Integer.parseInt(args[2]) : 8082;
        String conversacion = "con-general";
        Gson gson = new Gson();

        try (Socket socket = new Socket(host, puerto)) {
            BufferedReader desdeServidor = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter haciaServidor = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            // Un hilo APARTE escucha lo que llega del servidor. Hace falta porque
            // el hilo principal se queda bloqueado esperando que escribas.
            Thread escucha = new Thread(() -> {
                try {
                    String linea;
                    while ((linea = desdeServidor.readLine()) != null) {
                        System.out.println("<< " + linea);
                    }
                } catch (IOException e) {
                    // conexión cerrada
                }
                System.out.println("Conexión cerrada por el servidor");
            });
            escucha.setDaemon(true); // no impide que el programa termine
            escucha.start();

            // Primero nos unimos a la conversación...
            JsonObject unirse = new JsonObject();
            unirse.addProperty("evento", Protocolo.UNIRSE);
            unirse.addProperty("conversacionId", conversacion);
            unirse.addProperty("usuarioId", nombre);
            haciaServidor.println(gson.toJson(unirse));

            // ...y después cada línea que escribas se envía como un mensaje.
            BufferedReader teclado = new BufferedReader(new InputStreamReader(System.in));
            String texto;
            while ((texto = teclado.readLine()) != null) {
                JsonObject enviar = new JsonObject();
                enviar.addProperty("evento", Protocolo.ENVIAR);
                enviar.addProperty("conversacionId", conversacion);
                enviar.addProperty("texto", texto);
                haciaServidor.println(gson.toJson(enviar));
            }
        }
    }
}