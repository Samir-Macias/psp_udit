
package es.udit.chat;

// Importamos assertEquals para comparar dos objetos.
// Si no son iguales, el test falla.
import static org.junit.jupiter.api.Assertions.assertEquals;

// Importamos Gson, la biblioteca que permite convertir
// objetos Java a JSON y JSON a objetos Java.
import com.google.gson.Gson;

// Importamos @Test para indicar que un método es una prueba automática.
import org.junit.jupiter.api.Test;

// Clase encargada de comprobar que nuestro modelo Mensaje funciona
// correctamente al convertirlo a JSON y recuperarlo.
class MensajeTest {

    // Esta anotación indica a JUnit que debe ejecutar este método
    // como una prueba automática.
    @Test
    void seConvierteAJsonYVuelveIgual() {

        // 1. Creamos un objeto Gson.
        // Gson será el encargado de realizar las conversiones.
        Gson gson = new Gson();

        // 2. Creamos un objeto de tipo Mensaje.
        // Este objeto contiene los datos originales del mensaje.
        Mensaje original = new Mensaje(
                "msg-000001",              // Identificador del mensaje
                "con-general",             // Identificador de la conversación
                "ana",                     // Emisor del mensaje
                "Hola",                    // Contenido del mensaje
                "2026-11-30T10:00:00Z"    // Fecha y hora de envío
        );

        // 3. Convertimos el objeto Java a una cadena de texto JSON.
        // toJson() transforma el objeto original en formato JSON.
        String json = gson.toJson(original);

        // 4. Convertimos el JSON nuevamente a un objeto Java.
        // fromJson() recibe el JSON y la clase a la que queremos convertirlo.
        Mensaje copia = gson.fromJson(json, Mensaje.class);

        // 5. Comparamos el objeto original con el objeto recuperado.
        // Si todos sus datos coinciden, el test pasa.
        // Si son diferentes, JUnit muestra un error y el test falla.
        assertEquals(original, copia);
    }
}
