package es.udit.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Como SesionCliente no usa red, se prueba con una simple lista como "cliente". */
class SesionClienteTest {

    private static final String UNIRSE =
            "{\"evento\":\"UNIRSE\",\"conversacionId\":\"con-general\",\"usuarioId\":\"ana\"}";
    private static final String ENVIAR =
            "{\"evento\":\"ENVIAR\",\"conversacionId\":\"con-general\",\"texto\":\"Hola\"}";

    @Test
    void quienSeUneYEnviaRecibeSuMensajeConEmisorPuestoPorElServidor() {
        List<String> bandeja = new ArrayList<>();
        SesionCliente ana = new SesionCliente(new GestorConversaciones(), bandeja::add);

        ana.procesar(UNIRSE);
        ana.procesar(ENVIAR);

        // assertEquals(1, bandeja.size());
        // assertTrue(bandeja.get(0).contains("\"emisorId\":\"ana\""));

        // ===== MONGO >>> CAMBIADO =====
        assertEquals(2, bandeja.size());
        assertTrue(bandeja.get(0).contains("HISTORIAL"));
        assertTrue(bandeja.get(1).contains("\"emisorId\":\"ana\""));
        // ===== MONGO <<< FIN =====
    }

    @Test
    void enviarSinHaberseUnidoDaNoParticipante() {
        List<String> bandeja = new ArrayList<>();
        SesionCliente ana = new SesionCliente(new GestorConversaciones(), bandeja::add);

        ana.procesar(ENVIAR);

        assertEquals(1, bandeja.size());
        assertTrue(bandeja.get(0).contains("NO_PARTICIPANTE"));
    }

    @Test
    void unEventoDesconocidoDaFormatoInvalido() {
        List<String> bandeja = new ArrayList<>();
        SesionCliente ana = new SesionCliente(new GestorConversaciones(), bandeja::add);

        ana.procesar("{\"evento\":\"VOLAR\"}");

        assertTrue(bandeja.get(0).contains("FORMATO_INVALIDO"));
    }

    @Test
    void siFallaLaLecturaNoSeUneNiRecibeUnHistorialVacio() {
        RepositorioMensajes repositorio = new RepositorioMensajes() {
            public void guardar(Mensaje mensaje) { }
            public List<Mensaje> ultimos(String conversacionId, int limite) {
                throw new IllegalStateException("detalle privado");
            }
        };
        GestorConversaciones gestor = new GestorConversaciones(repositorio);
        List<String> bandeja = new ArrayList<>();
        SesionCliente ana = new SesionCliente(gestor, bandeja::add);

        ana.procesar(UNIRSE);

        assertEquals(1, bandeja.size());
        assertTrue(bandeja.get(0).contains("ERROR_INTERNO"));
        assertTrue(!bandeja.get(0).contains("detalle privado"));
        assertTrue(!gestor.estaUnido("con-general", ana));
    }

    @Test
    void siFallaElGuardadoNoDifundeElMensajeYNotificaAlEmisor() {
        RepositorioMensajes repositorio = new RepositorioMensajes() {
            public void guardar(Mensaje mensaje) {
                throw new IllegalStateException("detalle privado");
            }
            public List<Mensaje> ultimos(String conversacionId, int limite) {
                return List.of();
            }
        };
        GestorConversaciones gestor = new GestorConversaciones(repositorio);
        List<String> bandejaAna = new ArrayList<>();
        List<String> bandejaLuis = new ArrayList<>();
        SesionCliente ana = new SesionCliente(gestor, bandejaAna::add);
        SesionCliente luis = new SesionCliente(gestor, bandejaLuis::add);
        ana.procesar(UNIRSE);
        luis.procesar(UNIRSE.replace("ana", "luis"));

        ana.procesar(ENVIAR);

        assertEquals(2, bandejaAna.size());
        assertTrue(bandejaAna.get(1).contains("ERROR_INTERNO"));
        assertTrue(!bandejaAna.get(1).contains("detalle privado"));
        assertEquals(1, bandejaLuis.size());
    }
}