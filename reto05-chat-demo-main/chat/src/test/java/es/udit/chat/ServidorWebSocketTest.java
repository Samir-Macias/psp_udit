package es.udit.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.junit.jupiter.api.Test;

class ServidorWebSocketTest {

    private static class ClientePrueba extends WebSocketClient {
        private final BlockingQueue<String> recibidos = new LinkedBlockingQueue<>();

        ClientePrueba(int puerto) {
            super(URI.create("ws://localhost:" + puerto));
        }

        @Override
        public void onOpen(ServerHandshake handshake) { }

        @Override
        public void onMessage(String mensaje) {
            recibidos.add(mensaje);
        }

        @Override
        public void onClose(int codigo, String motivo, boolean remoto) { }

        @Override
        public void onError(Exception error) {
            System.err.println("Error del cliente de prueba: " + error.getClass().getSimpleName());
        }

        JsonObject recibir() throws InterruptedException {
            String mensaje = recibidos.poll(5, TimeUnit.SECONDS);
            assertNotNull(mensaje, "El servidor no respondió a tiempo");
            return JsonParser.parseString(mensaje).getAsJsonObject();
        }
    }

    @Test
    void dosClientesIntercambianMensajesYUnTerceroRecibeElHistorial() throws Exception {
        CountDownLatch iniciado = new CountDownLatch(1);
        ServidorWebSocket servidor = new ServidorWebSocket(0, new MemoriaRepositorioMensajes()) {
            @Override
            public void onStart() {
                super.onStart();
                iniciado.countDown();
            }
        };
        servidor.start();
        try {
            assertTrue(iniciado.await(5, TimeUnit.SECONDS), "El servidor no arrancó a tiempo");
            ClientePrueba ana = new ClientePrueba(servidor.getPort());
            ClientePrueba luis = new ClientePrueba(servidor.getPort());
            ClientePrueba nuevo = new ClientePrueba(servidor.getPort());
            try {
                assertTrue(ana.connectBlocking(5, TimeUnit.SECONDS));
                assertTrue(luis.connectBlocking(5, TimeUnit.SECONDS));
                ana.send("{\"evento\":\"UNIRSE\",\"conversacionId\":\"general\",\"usuarioId\":\"ana\"}");
                luis.send("{\"evento\":\"UNIRSE\",\"conversacionId\":\"general\",\"usuarioId\":\"luis\"}");
                assertEquals("HISTORIAL", ana.recibir().get("evento").getAsString());
                assertEquals("HISTORIAL", luis.recibir().get("evento").getAsString());

                ana.send("{\"evento\":\"ENVIAR\",\"conversacionId\":\"general\",\"texto\":\"Hola\"}");
                JsonObject mensajeAna = ana.recibir();
                JsonObject mensajeLuis = luis.recibir();
                assertEquals("MENSAJE", mensajeAna.get("evento").getAsString());
                assertEquals(mensajeAna, mensajeLuis);
                assertEquals("ana", mensajeLuis.getAsJsonObject("mensaje").get("emisorId").getAsString());

                assertTrue(nuevo.connectBlocking(5, TimeUnit.SECONDS));
                nuevo.send("{\"evento\":\"UNIRSE\",\"conversacionId\":\"general\",\"usuarioId\":\"nuevo\"}");
                JsonObject historial = nuevo.recibir();
                assertEquals("HISTORIAL", historial.get("evento").getAsString());
                assertEquals(mensajeAna.getAsJsonObject("mensaje"), historial.getAsJsonArray("mensajes").get(0));
            } finally {
                ana.closeBlocking();
                luis.closeBlocking();
                nuevo.closeBlocking();
            }
        } finally {
            servidor.stop(1000);
        }
    }
}
