package es.udit.chat;

/**
 * Un cliente conectado, visto desde el gestor de conversaciones.
 *
 * Es una interfaz: el gestor sabe QUÉ puede hacer un cliente (recibir un
 * texto), pero no CÓMO. Más adelante ManejadorConexion la implementará
 * escribiendo en un Socket TCP, y con WebSocket será otra clase distinta.
 * En las pruebas usamos un canal falso que solo guarda lo que recibe.
 */
public interface CanalCliente {

    /** Envía una línea de texto (un JSON del protocolo) a este cliente. */
    void enviar(String json);
}