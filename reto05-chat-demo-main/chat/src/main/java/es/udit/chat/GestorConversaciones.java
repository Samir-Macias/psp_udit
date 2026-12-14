package es.udit.chat;

import java.time.Instant;
// ===== MONGO >>> NUEVO =====
import java.util.List;
// ===== MONGO <<< FIN =====
import java.util.Map;
import java.util.Set;
// ===== MONGO >>> NUEVO =====
import java.util.UUID;
// ===== MONGO <<< FIN ====
import java.util.concurrent.ConcurrentHashMap;
//import java.util.concurrent.atomic.AtomicLong;

/**
 * Guarda quién está en cada conversación y reparte los mensajes.
 *
 * ES UN OBJETO COMPARTIDO: lo usan a la vez todos los hilos del servidor
 * (uno por cliente). Por eso usa estructuras seguras para varios hilos.
 */
public class GestorConversaciones {

    // ===== MONGO >>> NUEVO =====
    /** Cuántos mensajes recibe un cliente al entrar en una conversación. */
    private static final int HISTORIAL_MAXIMO = 50;
    // ===== MONGO <<< FIN =====

    // conversacionId -> conjunto de clientes unidos a ella.
    // ConcurrentHashMap permite que varios hilos lean y modifiquen el mapa
    // a la vez sin corromperlo (con un HashMap normal NO sería seguro).
    private final Map<String, Set<CanalCliente>> conversaciones = new ConcurrentHashMap<>();

    // ===== MONGO >>> NUEVO =====
    // Dónde se guardan los mensajes (memoria o MongoDB): el gestor no lo sabe.
    private final RepositorioMensajes repositorio;

    /** Sin argumentos: guarda en memoria. Lo usan las pruebas y el servidor TCP. */
    public GestorConversaciones() {
        this(new MemoriaRepositorioMensajes());
    }

    public GestorConversaciones(RepositorioMensajes repositorio) {
        this.repositorio = repositorio;
    }
    // ===== MONGO <<< FIN =====



    // Contador para los id de los mensajes. AtomicLong garantiza que dos
    // hilos nunca obtienen el mismo número, sin necesidad de bloquear nada.
    //private final AtomicLong contadorMensajes = new AtomicLong();

    /** Añade un cliente a una conversación (la crea si no existía). */
    public void unir(String conversacionId, CanalCliente canal) {
        conversaciones
                // computeIfAbsent es atómico: si dos hilos crean la misma
                // conversación a la vez, solo se crea un conjunto.
                .computeIfAbsent(conversacionId, id -> ConcurrentHashMap.newKeySet())
                .add(canal);
    }

    /** Saca a un cliente de una conversación. */
    public void salir(String conversacionId, CanalCliente canal) {
        Set<CanalCliente> unidos = conversaciones.get(conversacionId);
        if (unidos != null) {
            unidos.remove(canal);
        }
    }

    /** Saca a un cliente de TODAS las conversaciones (cuando se desconecta). */
    public void salirDeTodas(CanalCliente canal) {
        for (Set<CanalCliente> unidos : conversaciones.values()) {
            unidos.remove(canal);
        }
    }

    /** ¿Está este cliente en la conversación? Sirve para el error NO_PARTICIPANTE. */
    public boolean estaUnido(String conversacionId, CanalCliente canal) {
        Set<CanalCliente> unidos = conversaciones.get(conversacionId);
        return unidos != null && unidos.contains(canal);
    }

    /**
     * Crea el mensaje y lo reparte a todos los unidos a la conversación.
     * El SERVIDOR pone el id y la fecha, no el cliente (ver docs/diseno-chat.md).
     * Devuelve el mensaje creado.
     *
     * LIMITACIÓN CONOCIDA: si dos hilos publican a la vez, dos clientes
     * podrían recibir los mensajes en distinto orden. Es un buen reto de
     * clase: ¿cómo se arregla? (pista: la palabra clave synchronized).
     */
    // public Mensaje publicar(String conversacionId, String emisorId, String texto) {
    //     long numero = contadorMensajes.incrementAndGet();
    //     Mensaje mensaje = new Mensaje(
    //             String.format("msg-%06d", numero), // msg-000001, msg-000002...
    //             conversacionId,
    //             emisorId,
    //             texto,
    //             Instant.now().toString()); // fecha UTC en formato ISO 8601

    //     // Convertimos a JSON UNA sola vez y se lo mandamos a todos.
    //     String json = Protocolo.mensajeJson(mensaje);

    //     Set<CanalCliente> unidos = conversaciones.get(conversacionId);
    //     if (unidos != null) {
    //         // Recorrer un conjunto concurrente es seguro aunque otro hilo
    //         // entre o salga mientras tanto.
    //         for (CanalCliente canal : unidos) {
    //             try {
    //                 canal.enviar(json);
    //             } catch (RuntimeException e) {
    //                 // Si un cliente falla, los demás deben recibirlo igual.
    //                 System.err.println("No se pudo enviar a un cliente: " + e.getMessage());
    //             }
    //         }
    //     }
    //     return mensaje;
    // }

        // ===== MONGO >>> CAMBIADO =====
    /**
     * Crea el mensaje, lo guarda y lo reparte a todos los unidos.
     * El SERVIDOR pone el id y la fecha, no el cliente.
     *
     * ID CON UUID: antes usábamos un contador (msg-000001...). Con mensajes
     * guardados en una base de datos, el contador vuelve a 1 al reiniciar el
     * servidor y repetiría ids que ya existen. Un UUID es único sin
     * necesidad de coordinar nada.
     *
     * LIMITACIÓN CONOCIDA (retos para clase): guardar en Mongo bloquea el hilo
     * de quien envía mientras tarda; y si dos hilos publican a la vez, dos
     * clientes podrían recibir los mensajes en distinto orden.
     */
    public Mensaje publicar(String conversacionId, String emisorId, String texto) {
        Mensaje mensaje = new Mensaje(
                "msg-" + UUID.randomUUID(),
                conversacionId,
                emisorId,
                texto,
                Instant.now().toString());

        // Solo repartimos el mensaje si se ha guardado correctamente.
        repositorio.guardar(mensaje);

        String json = Protocolo.mensajeJson(mensaje);
        Set<CanalCliente> unidos = conversaciones.get(conversacionId);
        if (unidos != null) {
            for (CanalCliente canal : unidos) {
                try {
                    canal.enviar(json);
                } catch (RuntimeException e) {
                    // Si un cliente falla, los demás deben recibirlo igual.
                    System.err.println("No se pudo enviar a un cliente: " + e.getMessage());
                }
            }
        }
        return mensaje;
    }
    // ===== MONGO <<< FIN =====

    // ===== MONGO >>> NUEVO =====
    /** Los últimos mensajes de una conversación. */
    public List<Mensaje> historial(String conversacionId) {
        return repositorio.ultimos(conversacionId, HISTORIAL_MAXIMO);
    }
    // ===== MONGO <<< FIN =====



}