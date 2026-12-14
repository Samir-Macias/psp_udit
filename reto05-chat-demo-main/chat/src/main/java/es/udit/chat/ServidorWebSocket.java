package es.udit.chat;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

// Con los demás imports:
// ===== MONGO >>> NUEVO =====
import io.github.cdimascio.dotenv.Dotenv;
// ===== MONGO <<< FIN =====

/**
 * Transporte WebSocket. Reutiliza SIN CAMBIOS Protocolo, SesionCliente y
 * GestorConversaciones: solo cambia cómo llegan y salen los mensajes.
 *
 * Diferencia con TCP: aquí NO creamos un hilo por cliente. La librería
 * mantiene un grupo de hilos y llama a onMessage cuando llega algo.
 */
public class ServidorWebSocket extends WebSocketServer {

    // UN solo gestor compartido, igual que en el servidor TCP.
    //private final GestorConversaciones gestor = new GestorConversaciones();

        // ===== MONGO >>> CAMBIADO =====
    // Antes: private final GestorConversaciones gestor = new GestorConversaciones();
    private final GestorConversaciones gestor;

    public ServidorWebSocket(int puerto, RepositorioMensajes repositorio) {
        super(new InetSocketAddress(puerto));
        this.gestor = new GestorConversaciones(repositorio);
    }
    // ===== MONGO <<< FIN =====

    // Para cada conexión WebSocket, su sesión. Mapa concurrente: lo usan varios hilos.
    private final Map<WebSocket, SesionCliente> sesiones = new ConcurrentHashMap<>();

    // public ServidorWebSocket(int puerto) {
    //     super(new InetSocketAddress(puerto));
    // }

    /** Un cliente nuevo se conecta: le creamos su sesión. */
    @Override
    public void onOpen(WebSocket conexion, ClientHandshake handshake) {
        // "conexion::send" = "para escribirle a este cliente, usa send de su WebSocket"
        sesiones.put(conexion, new SesionCliente(gestor, conexion::send));
        System.out.println("Cliente conectado: " + conexion.getRemoteSocketAddress());
    }

    /** Llega un mensaje: lo procesa la sesión de ese cliente. */
    @Override
    public void onMessage(WebSocket conexion, String mensaje) {
        SesionCliente sesion = sesiones.get(conexion);
        if (sesion != null) {
            sesion.procesar(mensaje);
        }
    }

    /** El cliente se desconecta: limpiamos, igual que el finally del TCP. */
    @Override
    public void onClose(WebSocket conexion, int codigo, String motivo, boolean remoto) {
        SesionCliente sesion = sesiones.remove(conexion);
        if (sesion != null) {
            gestor.salirDeTodas(sesion);
        }
        System.out.println("Cliente desconectado");
    }

    @Override
    public void onError(WebSocket conexion, Exception e) {
        System.err.println("Error en WebSocket: " + e.getMessage());
    }

    @Override
    public void onStart() {
        System.out.println("Servidor WebSocket escuchando en el puerto " + getPort());
    }

    // public static void main(String[] args) {
    //     // Los servicios en la nube (Render) indican el puerto en la variable PORT.
    //     String puertoEntorno = System.getenv("PORT");
    //     int puerto = puertoEntorno != null ? Integer.parseInt(puertoEntorno) : 8080;
    //     new ServidorWebSocket(puerto).start(); // start() arranca el servidor en sus propios hilos
    // }

        // ===== MONGO >>> CAMBIADO =====
    public static void main(String[] args) {
        // Carga el fichero .env de la carpeta desde donde se ejecuta Java (chat/).
        // Si no existe, no pasa nada. dotenv.get() mira PRIMERO las variables del
        // sistema y después el .env: en Render mandan las de Render, en tu PC el .env.
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();

        String puertoEntorno = dotenv.get("PORT");
        int puerto = puertoEntorno != null ? Integer.parseInt(puertoEntorno) : 8080;

        String uri = dotenv.get("MONGODB_URI");
        if (uri == null || uri.isBlank()) {
            System.err.println("MONGODB_URI no definida: configura la conexión a MongoDB.");
            System.exit(1);
            return;
        }
        RepositorioMensajes repositorio;
        try {
            repositorio = new MongoRepositorioMensajes(uri, "udit_chat");
            System.out.println("Conectado a MongoDB");
        } catch (RuntimeException e) {
            // No mostramos la cadena de conexión: lleva la contraseña.
            System.err.println("No se pudo conectar a MongoDB (" + e.getClass().getSimpleName()
                    + "). Revisa MONGODB_URI y Network Access en Atlas.");
            System.exit(1);
            return;
        }
        new ServidorWebSocket(puerto, repositorio).start();
    }
    // ===== MONGO <<< FIN =====
}