# Reto 05 · Chat en tiempo real

- **Módulo:** Programación de Servicios y Procesos (PSP) · 2.º DAM
- **Autor:** [Samir Macias]
- **Tecnologías:** Java 17, Maven, WebSocket, MongoDB Atlas y Flutter

## 📱 Producto final

Aplicación de chat grupal con una interfaz de tonos neutros. Cada persona
introduce un nombre, entra en la conversación general y puede enviar y recibir
mensajes en tiempo real. Al entrar se muestran los últimos mensajes guardados.

| Acceso | Conversación |
|---|---|
| <img src="img/capturas/acceso.png" alt="Pantalla de acceso al chat" width="300"> | <img src="img/capturas/conversacion.png" alt="Conversación de ejemplo" width="300"> |

La conversación muestra mensajes ficticios de una sesión de demostración.

## 🎯 Objetivo del reto

Construir un servidor de chat que atienda a varios clientes, aplique conceptos
de sockets y concurrencia, utilice WebSocket para comunicarse con la aplicación
y guarde el historial en MongoDB.

## 🛠️ Tecnologías y conceptos

| Componente | Uso en el proyecto |
|---|---|
| **Java 17 y Maven** | Implementación, compilación y gestión de dependencias del servidor. |
| **TCP y `ServerSocket`** | Servidor alternativo que atiende cada conexión en un hilo. |
| **WebSocket** | Comunicación bidireccional en tiempo real entre la app y el servidor. |
| **Gson y JSON** | Conversión de los eventos y mensajes del protocolo. |
| **Concurrencia** | Estructuras concurrentes para gestionar clientes y conversaciones compartidas. |
| **MongoDB Atlas** | Almacenamiento y consulta del historial del servidor WebSocket. |
| **Flutter y Dart** | Interfaz de acceso y pantalla de conversación. |
| **JUnit 5 y Flutter Test** | Pruebas del servidor y de la interfaz. |

## 📂 Organización del proyecto

```text
reto05-chat-demo-main/
├── chat/    Servidor Java, pruebas y página de prueba WebSocket
├── app/     Cliente Flutter
└── docs/    Documento de diseño de referencia
```

En el servidor, `ServidorChat` gestiona TCP y `ServidorWebSocket` gestiona
WebSocket. Ambos reutilizan la lógica de `SesionCliente`, `Protocolo` y
`GestorConversaciones`. `MongoRepositorioMensajes` guarda los mensajes y
`MemoriaRepositorioMensajes` permite trabajar en memoria.

## 💬 Funcionamiento y protocolo

Los clientes intercambian objetos JSON con el servidor:

| Evento | Dirección | Función |
|---|---|---|
| `UNIRSE` | Cliente → servidor | Entrar en una conversación con un identificador de usuario. |
| `ENVIAR` | Cliente → servidor | Enviar texto a una conversación a la que ya se ha unido. |
| `HISTORIAL` | Servidor → cliente | Entregar los últimos 50 mensajes al entrar. |
| `MENSAJE` | Servidor → clientes | Distribuir un mensaje guardado a los clientes conectados. |
| `ERROR` | Servidor → cliente | Comunicar un error de formato, participación o persistencia. |

Ejemplo de entrada y envío:

```json
{"evento":"UNIRSE","conversacionId":"con-general","usuarioId":"ana"}
```

```json
{"evento":"ENVIAR","conversacionId":"con-general","texto":"Hola al grupo"}
```

El servidor asigna el identificador y la fecha de cada mensaje. El texto debe
tener entre 1 y 1000 caracteres y el cliente debe haberse unido antes de enviar.
El evento `HISTORIAL` lo utiliza la implementación actual, aunque no aparece en
el documento de diseño de referencia.

## 🚀 Cómo ejecutar el proyecto

### Requisitos

- JDK 17 o superior y Maven.
- Flutter instalado con Dart compatible con el proyecto (`^3.13.3`).
- Chrome para ejecutar la versión web.
- Una base de datos MongoDB accesible, por ejemplo en Atlas.

### 1. Configurar MongoDB

1. En MongoDB Atlas, crea un usuario de base de datos con permiso de lectura y
   escritura sobre `udit_chat`.
2. En **Network Access**, autoriza la IP desde la que te conectarás. Si cambia
   de red, puede que tengas que actualizarla.
3. En `chat/`, crea un archivo `.env` a partir de `.env.example` y configura
   `MONGODB_URI` con tu cadena de conexión. Si `.env` ya existe, edítalo sin
   sobrescribirlo. También puedes definir la variable en el entorno.
4. Si el usuario o la contraseña contienen caracteres especiales, codifícalos
   para su uso en una URI. No compartas la cadena ni la contraseña.

La aplicación utiliza la base de datos `udit_chat` y la colección `mensajes`.
El puerto WebSocket por defecto es **8080**; puede cambiarse con `PORT`.

### 2. Iniciar el servidor

En una terminal, desde la raíz del proyecto:

```bash
cd chat
mvn compile exec:java -Dexec.mainClass=es.udit.chat.ServidorWebSocket
```

Espera los mensajes «Conectado a MongoDB» y «Servidor WebSocket escuchando…».
Deja esta terminal abierta. Si MongoDB no está disponible, el servidor no
arranca; si falla al guardar un mensaje, informa del error y no lo distribuye.

### 3. Iniciar la aplicación

Abre **otra terminal** desde la raíz del proyecto:

```bash
cd app
flutter pub get
flutter run -d chrome
```

Introduce un nombre y pulsa **Entrar al chat**. Por defecto, la app se conecta
a `ws://localhost:8080`. Si has cambiado el puerto del servidor, inicia Flutter
indicando la dirección correspondiente, por ejemplo:

```bash
flutter run -d chrome --dart-define=SERVIDOR=ws://localhost:8081
```

Para detener el servidor o Flutter, pulsa `Ctrl+C` en su terminal.

## ✅ Verificación

En una terminal, desde `chat/`, ejecuta:

```bash
mvn test
```

Las pruebas incluyen validación del protocolo, concurrencia y conexiones
WebSocket entre varios clientes. La prueba WebSocket utiliza almacenamiento
en memoria: no comprueba por sí sola MongoDB.

Para comprobar la persistencia **real** en MongoDB, con la configuración
anterior preparada, ejecuta desde `chat/`:

```bash
mvn -Dtest=MongoRepositorioMensajesTest -Dmongo.integration=true test
```

Esta prueba crea un mensaje temporal, lo recupera con una conexión nueva y lo
elimina. Se ejecuta por separado para no acceder a la base de datos en cada
`mvn test`.

Como comprobación manual, abre la aplicación en dos pestañas con nombres
distintos y envía un mensaje. Reinicia el servidor y vuelve a entrar: el
mensaje guardado debe aparecer en el historial.

Para probar la interfaz Flutter, desde `app/`:

```bash
flutter test
```

## 🧐 Reflexión y pensamiento crítico

1. **¿Por qué WebSocket?** Mantiene una conexión bidireccional abierta para
   enviar mensajes a los clientes sin que tengan que consultarlos continuamente.
2. **¿Por qué hay que controlar la concurrencia?** Varios clientes pueden actuar
   al mismo tiempo y compartir el gestor de conversaciones y las conexiones.
3. **¿Qué aporta MongoDB?** Permite conservar los mensajes después de cerrar
   el servidor y recuperar el historial de cada conversación.
4. **¿Por qué separar transporte y protocolo?** La lógica de eventos puede
   reutilizarse tanto con TCP como con WebSocket.

## 🐞 Dificultades y limitaciones

- **MongoDB no conecta:** revisa la URI, los permisos del usuario y la IP
  autorizada en Atlas. No compartas las credenciales al pedir ayuda.
- **Flutter no encuentra `pubspec.yaml`:** ejecuta los comandos de Flutter
  dentro de `app/`, no dentro de `chat/`.
- **Modo TCP:** el servidor TCP utiliza memoria, no MongoDB; sus mensajes se
  pierden al detenerlo. La app Flutter usa WebSocket.
- **Seguridad:** el nombre no es una autenticación y, en local, `ws://` no
  cifra la comunicación. Para un despliegue público hacen falta autenticación
  y una conexión cifrada `wss://`.
- **Orden:** si varios clientes envían al mismo tiempo, el orden de entrega
  puede ser distinto entre clientes.

## 📦 Entrega y protección de datos

El repositorio debe incluir el código fuente y la entrega debe acompañarse de
un ZIP de `chat/`. Antes de publicar o comprimir, comprueba que no se incluyan
archivos `.env`, contraseñas, claves privadas ni la carpeta generada `target/`.
