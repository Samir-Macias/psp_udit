# Servidor de chat

Servidor Java 17 con transporte TCP y WebSocket. El servidor WebSocket
guarda los mensajes en MongoDB y envía los 50 más recientes al unirse.

## Configurar MongoDB Atlas

1. Crea un usuario de base de datos y autoriza la IP desde la que te conectarás
   en **Network Access** de Atlas.
2. Crea un archivo `.env` dentro de esta carpeta y define en él `MONGODB_URI`
   con tu URI de Atlas. En el repositorio puedes copiar `.env.example` como
   punto de partida. No compartas ni subas `.env`.
   Si el usuario o la contraseña contienen caracteres especiales, codifícalos
   para una URI. También puedes definir `MONGODB_URI` como variable de entorno.
3. La aplicación usa la base de datos `udit_chat` y la colección `mensajes`.
   El usuario de MongoDB necesita permiso de lectura y escritura en esa base.

## Ejecutar y comprobar

Desde esta carpeta:

```sh
mvn test
mvn compile exec:java -Dexec.mainClass=es.udit.chat.ServidorWebSocket
```

Para comprobar la conexión real y la persistencia, ejecuta:

```sh
mvn -Dtest=MongoRepositorioMensajesTest -Dmongo.integration=true test
```

Esta prueba crea un mensaje temporal y lo elimina al terminar. No se ejecuta
con `mvn test` para evitar acceder a la base de datos sin pedirlo.

El servidor escucha en el puerto `8080`, o en el indicado por `PORT`.
Si no hay URI o falla la conexión, no arranca. Si falla MongoDB durante
el uso, devuelve `ERROR_INTERNO` y no difunde el mensaje que no pudo guardar.

Abre `prueba-websocket.html` en dos pestañas, conéctalas y envía un mensaje.
Reinicia el servidor y vuelve a conectarte: el mensaje debe aparecer en el
historial. El servidor TCP `es.udit.chat.ServidorChat` usa memoria, no MongoDB.

El evento `HISTORIAL` ya lo usan el servidor y el cliente de ejemplo, aunque
no aparece en el documento de diseño. No hay autenticación de usuarios.

Antes de entregar, revisa que ni Git ni el ZIP incluyan `.env`, contraseñas,
claves privadas ni archivos generados como `target/`.