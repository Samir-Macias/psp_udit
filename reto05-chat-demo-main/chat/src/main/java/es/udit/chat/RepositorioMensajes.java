package es.udit.chat;

import java.util.List;

/**
 * Dónde se guardan los mensajes. Es una interfaz: el gestor sabe QUÉ se
 * puede hacer (guardar y consultar), pero no DÓNDE se guarda (memoria,
 * MongoDB, MySQL...). Cambiar de base de datos no obliga a tocar el resto.
 */
public interface RepositorioMensajes {

    /** Guarda un mensaje. */
    void guardar(Mensaje mensaje);

    /** Los últimos mensajes de una conversación, del más antiguo al más reciente. */
    List<Mensaje> ultimos(String conversacionId, int limite);
}