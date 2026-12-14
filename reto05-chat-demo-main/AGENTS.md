# UDIT Chat Demo · Instrucciones para agentes

## Contexto
Demo didáctica de un chat grupal en tiempo real para 2.º DAM (UDIT FP),
módulo PSP. Los alumnos deben poder leer, entender y explicar cada línea.
La prioridad es la claridad, no la sofisticación.

## Estructura
- chat/  servidor Java (Maven, paquete es.udit.chat)
- app/   cliente Flutter (solo cuando se pida)
- docs/  documentación; docs/diseno-chat.md es la referencia del diseño

## Tecnología
Java 17, Maven, Gson (JSON), JUnit 5. Sin Spring Boot.
Etapa 1: TCP con ServerSocket e hilos. Etapa 2: WebSocket.
Etapa 3: MongoDB. Etapa 4: Flutter. Etapa 5: despliegue en Render.

## Diseño (respetar docs/diseno-chat.md)
Clases: ServidorChat, ManejadorConexion, GestorConversaciones, Mensaje.
Eventos: UNIRSE, ENVIAR, MENSAJE, ERROR. No inventar eventos ni campos.
El transporte (TCP o WebSocket) va aislado: el protocolo no cambia.

## Reglas
1. Hacer solo lo que pide el prompt actual. No adelantar etapas.
2. Código sencillo, con comentarios que expliquen el porqué.
3. Una responsabilidad por clase. Pocas clases, pocas carpetas.
4. Antes de crear o cambiar archivos, explicar qué vas a hacer.
5. Si hay una decisión de arquitectura, proponer opciones y esperar.
6. No añadir librerías, Docker ni funcionalidades que no se pidan.
7. Nunca poner contraseñas ni cadenas de conexión en el código ni en Git.
   Se leen de variables de entorno (.env está en .gitignore).
8. No modificar app/ ni docs/ sin permiso.
9. Tras cada cambio: ejecutar `mvn test` y explicar el resultado.