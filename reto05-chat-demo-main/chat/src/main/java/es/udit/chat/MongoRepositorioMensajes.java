package es.udit.chat;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.bson.Document;

/**
 * Guarda los mensajes en MongoDB (Atlas). Cada mensaje es un DOCUMENTO de
 * la colección "mensajes". Es la única clase que conoce MongoDB.
 */
public class MongoRepositorioMensajes implements RepositorioMensajes, AutoCloseable {

    private final MongoClient cliente;
    private final MongoCollection<Document> coleccion;

    public MongoRepositorioMensajes(String uri, String nombreBaseDatos) {
        MongoClientSettings ajustes = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                // Si Atlas no responde, fallamos en 5 s en vez de esperar 30.
                // En Render (plan gratuito) la CPU es muy pequeña y la primera
                // conexión puede tardar bastante: damos 30 s antes de rendirnos.
                .applyToClusterSettings(b -> b.serverSelectionTimeout(30, TimeUnit.SECONDS))
                .build();
        cliente = MongoClients.create(ajustes);
        coleccion = cliente.getDatabase(nombreBaseDatos).getCollection("mensajes");

        // Un ÍNDICE hace rápida la búsqueda "mensajes de una conversación por fecha".
        // Además, esta orden obliga a conectar YA: si algo está mal (clave, IP
        // no permitida...) el servidor falla al arrancar y no cuando llega el primer mensaje.
        try {
            coleccion.createIndex(Indexes.ascending("conversacionId", "enviadoEn"));
        } catch (RuntimeException e) {
            cliente.close();
            throw e;
        }
    }

    @Override
    public void guardar(Mensaje m) {
        Document documento = new Document("_id", m.id()) // el id del mensaje es la clave
                .append("conversacionId", m.conversacionId())
                .append("emisorId", m.emisorId())
                .append("texto", m.texto())
                // La fecha se guarda como fecha de verdad (tipo Date de Mongo),
                // no como texto: así se puede ordenar correctamente.
                .append("enviadoEn", Date.from(Instant.parse(m.enviadoEn())));
        coleccion.insertOne(documento);
    }

    @Override
    public List<Mensaje> ultimos(String conversacionId, int limite) {
        List<Mensaje> resultado = new ArrayList<>();
        // Pedimos los MÁS RECIENTES primero y solo "limite" de ellos...
        for (Document d : coleccion.find(Filters.eq("conversacionId", conversacionId))
                .sort(Sorts.descending("enviadoEn"))
                .limit(limite)) {
            resultado.add(new Mensaje(
                    d.getString("_id"),
                    d.getString("conversacionId"),
                    d.getString("emisorId"),
                    d.getString("texto"),
                    d.getDate("enviadoEn").toInstant().toString()));
        }
        // ...y les damos la vuelta para entregarlos del más antiguo al más reciente.
        Collections.reverse(resultado);
        return resultado;
    }

    @Override
    public void close() {
        cliente.close();
    }
}