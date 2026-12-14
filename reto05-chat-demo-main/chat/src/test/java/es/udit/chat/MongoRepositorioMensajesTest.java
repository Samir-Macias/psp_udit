package es.udit.chat;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.model.Filters;
import io.github.cdimascio.dotenv.Dotenv;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

class MongoRepositorioMensajesTest {

    @Test
    @EnabledIfSystemProperty(named = "mongo.integration", matches = "true")
    void guardaYRecuperaElMensajeConUnaNuevaConexion() {
        String uri = Dotenv.configure().ignoreIfMissing().load().get("MONGODB_URI");
        assertTrue(uri != null && !uri.isBlank(), "Falta MONGODB_URI");

        String id = "prueba-" + UUID.randomUUID();
        Mensaje mensaje = new Mensaje(id, id, "prueba", "Prueba de conexión", Instant.now().toString());
        try {
            try {
                try (MongoRepositorioMensajes repositorio = new MongoRepositorioMensajes(uri, "udit_chat")) {
                    repositorio.guardar(mensaje);
                }
                try (MongoRepositorioMensajes repositorio = new MongoRepositorioMensajes(uri, "udit_chat")) {
                    assertTrue(repositorio.ultimos(id, 50).stream().anyMatch(m -> id.equals(m.id())),
                            "No se recuperó el mensaje guardado");
                }
            } finally {
                // Solo se borra el documento creado por esta prueba.
                try (MongoClient cliente = MongoClients.create(uri)) {
                    cliente.getDatabase("udit_chat").getCollection("mensajes")
                            .deleteOne(Filters.eq("_id", id));
                }
            }
        } catch (RuntimeException e) {
            // El detalle podría incluir datos de conexión.
            fail("Falló la prueba de MongoDB: " + e.getClass().getSimpleName());
        }
    }
}
