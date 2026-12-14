package es.udit.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Guarda los mensajes en una lista, en la memoria del programa. Se pierden
 * al apagar el servidor. Sirve para las pruebas y para arrancar sin MongoDB.
 */
public class MemoriaRepositorioMensajes implements RepositorioMensajes {

    // Lista segura para varios hilos (los mensajes llegan desde hilos distintos).
    private final List<Mensaje> mensajes = new CopyOnWriteArrayList<>();

    @Override
    public void guardar(Mensaje mensaje) {
        mensajes.add(mensaje);
    }

    @Override
    public List<Mensaje> ultimos(String conversacionId, int limite) {
        List<Mensaje> deLaConversacion = new ArrayList<>();
        for (Mensaje m : mensajes) {
            if (m.conversacionId().equals(conversacionId)) {
                deLaConversacion.add(m);
            }
        }
        // Nos quedamos solo con los últimos "limite" mensajes.
        int desde = Math.max(0, deLaConversacion.size() - limite);
        return new ArrayList<>(deLaConversacion.subList(desde, deLaConversacion.size()));
    }
}