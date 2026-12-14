package es.udit.chat;

/**
 * Se lanza cuando un mensaje que llega no cumple el protocolo.
 * Lleva un "codigo" estable (FORMATO_INVALIDO, MENSAJE_INVALIDO...) que el
 * servidor enviará al cliente dentro de un evento ERROR.
 *
 * Extiende Exception (no RuntimeException) a propósito: obliga a quien llama
 * a tratar el error, y así no se nos olvida responder al cliente.
 */
public class ProtocoloException extends Exception {

    private final String codigo;

    public ProtocoloException(String codigo, String mensaje) {
        super(mensaje); // el texto legible viaja en la propia excepción
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}