# Diseño del chat · Equipo N

> **EJEMPLO DE REFERENCIA (PSP · Sprint 1).** Documento de diseño, **no es una implementación**. Cada equipo lo adapta y lo valida con el profesor.
> Lo marcado como **propuesta** se decide con AD y con el profesor. Borrad este bloque en vuestra versión.

| | |
|---|---|
| Proyecto | UDIT FP · Proyecto Integrado IT 2026/27 |
| Equipo | 2.º DAM · Equipo N |
| Asignaturas | PSP y AD |
| Responsables | ⟨nombres y usuarios de GitHub⟩ |
| Versión | 0.1 (Sprint 1) |
| Estado | Pendiente de validación del profesor |
| Evidencia | Este documento y los diagramas Mermaid que contiene |

---

## 1. Objetivo y alcance

**Objetivo:** que dos o más usuarios de la APP puedan intercambiar mensajes de texto en tiempo real, a través de un servidor que atiende varias conexiones a la vez.

| Se define ahora (Sprint 1) | Se construye después |
|---|---|
| Modelo de mensaje y de conversación | Servidor local con hilos: Sprint 2 |
| Protocolo de mensajes | Chat integrado en la APP y desplegado: Sprint 3 |
| Comportamiento ante desconexiones | Guardado y recuperación de mensajes (AD): Sprint 3 |
| Reglas de concurrencia y validación | Pruebas con varios usuarios: Sprint 4 |

Fuera de alcance: llamadas, vídeo, envío de ficheros, notificaciones push y autenticación (ampliación posible).

## 2. Arquitectura cliente-servidor

```mermaid
flowchart LR
    A1["APP Flutter<br/>(María)"] -->|"mensajes JSON"| S
    A2["APP Flutter<br/>(Carlos)"] -->|"mensajes JSON"| S
    A3["APP Flutter<br/>(Lucía)"] -->|"mensajes JSON"| S
    subgraph srv ["Servidor de chat (Java)"]
        S["ServidorChat"] --> H1["ManejadorConexion 1"]
        S --> H2["ManejadorConexion 2"]
        S --> H3["ManejadorConexion 3"]
        H1 --> G["GestorConversaciones"]
        H2 --> G
        H3 --> G
    end
    G -.->|"Sprint 3"| DB[("Persistencia<br/>(AD)")]
```

| Componente | Responsabilidad |
|---|---|
| **Cliente (APP)** | Abre la conexión, envía y muestra mensajes |
| **ServidorChat** | Espera nuevas conexiones y crea un manejador para cada una |
| **ManejadorConexion** | Atiende a un cliente: lee sus mensajes y le envía los que le llegan |
| **GestorConversaciones** | Sabe quién está en cada conversación y reparte cada mensaje a los conectados |
| **Persistencia** | Guarda y recupera mensajes por conversación (la hace AD en el Sprint 3) |

## 3. Modelo de datos del chat

Se diseña con **conversaciones** y no con «emisor y destinatario». Un chat de dos personas es una conversación con dos participantes, y así el mismo modelo sirve para grupos y permite recuperar el historial **por conversación**, que es lo que AD guardará en el Sprint 3.

### 3.1 Usuario

| Campo | Tipo | Ejemplo |
|---|---|---|
| `id` | cadena | `usr-0001` |
| `nombre` | cadena | `María` |

La autenticación queda fuera del Sprint 1. El cliente se identifica con su `id`.

### 3.2 Conversación

| Campo | Tipo | Ejemplo |
|---|---|---|
| `id` | cadena | `con-0001` |
| `tipo` | `PRIVADA` o `GRUPO` | `PRIVADA` |
| `participantes` | lista de `id` de usuario | `["usr-0001", "usr-0002"]` |
| `creadaEn` | fecha-hora ISO 8601 UTC | `2026-11-24T16:00:00Z` |

### 3.3 Mensaje

| Campo | Tipo | Obligatorio | Descripción | Ejemplo |
|---|---|---|---|---|
| `id` | cadena | Sí (lo pone el servidor) | Identificador único | `msg-000123` |
| `conversacionId` | cadena | Sí | Conversación a la que pertenece | `con-0001` |
| `emisorId` | cadena | Sí | Quién lo envía (lo comprueba el servidor) | `usr-0001` |
| `tipo` | cadena | Sí | De momento solo `TEXTO` | `TEXTO` |
| `texto` | cadena | Sí | Contenido. Entre 1 y 1000 caracteres | `Hola Carlos` |
| `enviadoEn` | fecha-hora | Sí (lo pone el servidor) | Momento de recepción en el servidor | `2026-11-24T16:05:10Z` |

**Decisión de diseño:** `id` y `enviadoEn` los asigna el servidor, no el cliente. Así el orden de los mensajes no depende del reloj de cada móvil.

## 4. Protocolo de mensajes

El protocolo está definido con **JSON**, y es independiente del medio de transporte (apartado 5). Cada mensaje del protocolo es un objeto JSON con un campo `evento`.

### 4.1 Del cliente al servidor

| Evento | Finalidad | Campos |
|---|---|---|
| `UNIRSE` | Entrar en una conversación | `conversacionId`, `usuarioId` |
| `ENVIAR` | Enviar un mensaje | `conversacionId`, `texto` |

### 4.2 Del servidor al cliente

| Evento | Finalidad | Campos |
|---|---|---|
| `UNIDO` | Confirma la entrada en la conversación | `conversacionId` |
| `CONFIRMACION` | Confirma que el mensaje se ha recibido | `mensajeId`, `entregadoA` (número de conectados que lo han recibido) |
| `MENSAJE` | Entrega un mensaje a los participantes conectados | El objeto `Mensaje` completo |
| `ERROR` | Informa de un problema | `codigo`, `mensaje` |

### 4.3 Ejemplos

```json
{ "evento": "UNIRSE", "conversacionId": "con-0001", "usuarioId": "usr-0001" }
```

```json
{ "evento": "ENVIAR", "conversacionId": "con-0001", "texto": "Hola Carlos" }
```

```json
{
  "evento": "MENSAJE",
  "mensaje": {
    "id": "msg-000123",
    "conversacionId": "con-0001",
    "emisorId": "usr-0001",
    "tipo": "TEXTO",
    "texto": "Hola Carlos",
    "enviadoEn": "2026-11-24T16:05:10Z"
  }
}
```

```json
{ "evento": "ERROR", "codigo": "NO_PARTICIPANTE", "mensaje": "No perteneces a la conversación con-0001" }
```

### 4.4 Códigos de error del chat

| `codigo` | Cuándo ocurre |
|---|---|
| `FORMATO_INVALIDO` | El JSON está mal formado o el `evento` no existe |
| `MENSAJE_INVALIDO` | `texto` vacío o con más de 1000 caracteres |
| `CONVERSACION_NO_EXISTE` | El `conversacionId` no existe |
| `NO_PARTICIPANTE` | El usuario intenta escribir en una conversación en la que no participa |
| `ERROR_INTERNO` | Fallo inesperado del servidor |

## 5. Transporte

La decisión del transporte afecta a cómo ASIR publica el chat, así que hay que **acordarla con ASIR y con el profesor**.

| Criterio | TCP con `ServerSocket` | WebSocket |
|---|---|---|
| Encaja con los contenidos de PSP (sockets e hilos) | Mucho | Menos directo |
| Paso por un proxy HTTPS (Nginx) | Más complejo | Natural |
| Uso desde Flutter | Posible | Habitual |
| Lo que dicen los entregables | — | El Sprint 3 de ASIR pide publicar el chat **por WebSocket detrás del proxy** |

**Decisión propuesta:** mantener el protocolo del apartado 4 sin cambios y aislar el transporte en una capa propia.

1. **Sprint 2:** prototipo local con `ServerSocket`, un `Socket` por cliente y un mensaje JSON por línea.
2. **Sprint 3:** pasar a WebSocket (`wss://equipoN.proyecto.udit.es/chat`, propuesta) cambiando solo la capa de transporte.

Es una propuesta pendiente de confirmar.

## 6. Recorrido de un mensaje

```mermaid
sequenceDiagram
    participant M as APP de María
    participant S as Servidor de chat
    participant C as APP de Carlos
    M->>S: UNIRSE (conversacion, usuario)
    S-->>M: UNIDO
    C->>S: UNIRSE (conversacion, usuario)
    S-->>C: UNIDO
    M->>S: ENVIAR (texto "Hola Carlos")
    S->>S: Validar, asignar id y fecha
    S-->>M: CONFIRMACION (mensajeId, entregadoA)
    S-->>C: MENSAJE (mensaje completo)
```

Pasos:

1. María escribe «Hola Carlos» y la APP envía `ENVIAR`.
2. El servidor valida el mensaje: formato, longitud y que María participe en la conversación.
3. El servidor le asigna `id` y `enviadoEn`.
4. El servidor busca en la conversación a los participantes **conectados**.
5. Envía `MENSAJE` a cada uno y `CONFIRMACION` a María.

## 7. Concurrencia

**Modelo propuesto para el Sprint 2:** un hilo por conexión.

| Cliente conectado | Hilo |
|---|---|
| María | Hilo 1 |
| Carlos | Hilo 2 |
| Lucía | Hilo 3 |

El hilo principal solo acepta conexiones y delega cada una en un `ManejadorConexion`.

### 7.1 Datos compartidos y sincronización

| Dato compartido | Riesgo | Solución propuesta |
|---|---|---|
| Mapa de conversaciones y sus conectados | Dos hilos modifican el mapa a la vez | Estructuras concurrentes (`ConcurrentHashMap` y conjuntos seguros) |
| Escritura en el socket de un cliente | Dos hilos envían a la vez al mismo cliente y mezclan los mensajes | Sincronizar el envío por conexión |
| Generación de `id` de mensaje | Dos mensajes con el mismo `id` | Generador atómico (`AtomicLong`) o UUID |

Es una propuesta de diseño, no una decisión definitiva sobre el rendimiento del servidor. Si el número de conexiones creciera, habría que valorar un `ExecutorService` con un grupo de hilos.

## 8. Qué pasa cuando alguien se desconecta

Caso: Carlos se desconecta y María le envía un mensaje.

| Opción | Descripción | Coste |
|---|---|---|
| A. Informar | El servidor confirma a María cuántos lo han recibido (`entregadoA`) | Bajo |
| B. Guardar y entregar después | Se guarda el mensaje y Carlos lo recibe al volver a conectarse | Necesita persistencia (AD, Sprint 3) |
| C. Reintentar | El servidor reintenta enviarlo | Complejo, y no resuelve la ausencia prolongada |

**Decisión propuesta:**

- **Sprint 2:** opción A. La persistencia no está implementada.
- **Sprint 3:** opción B, usando el historial por conversación que guarda AD. Al conectarse, la APP pide los mensajes pendientes.

Pendiente de validar.

## 9. Validación y seguridad

El Sprint 3 pide que las medidas de seguridad del chat estén aplicadas y documentadas. Se definen desde ahora:

| Medida | Regla |
|---|---|
| Validación del texto | Entre 1 y 1000 caracteres. Se descarta cualquier campo no esperado |
| Control de quién escribe | Solo pueden escribir los participantes de la conversación (`NO_PARTICIPANTE`) |
| Identidad del emisor | La asigna el servidor a partir de la conexión, no la envía el cliente |
| Conexión cifrada | `wss` cuando el chat esté publicado en la nube (Sprint 3) |
| Datos sensibles | Nunca se registran mensajes completos en los logs |

## 10. Organización prevista del código (Sprint 2)

```mermaid
classDiagram
    class ServidorChat {
        -int puerto
        +iniciar()
    }
    class ManejadorConexion {
        -String usuarioId
        +run()
        +enviar(Mensaje m)
    }
    class GestorConversaciones {
        +unir(conversacionId, manejador)
        +difundir(Mensaje m)
    }
    class Mensaje {
        -String id
        -String conversacionId
        -String emisorId
        -String texto
        -String enviadoEn
    }
    ServidorChat --> ManejadorConexion : crea uno por conexion
    ManejadorConexion --> GestorConversaciones : usa
    GestorConversaciones --> Mensaje : reparte
```

| Clase | Responsabilidad |
|---|---|
| `ServidorChat` | Inicia el servidor y espera conexiones |
| `ManejadorConexion` | Gestiona la comunicación con un cliente |
| `GestorConversaciones` | Mantiene los participantes conectados y reparte mensajes |
| `Mensaje` | Representa los datos de un mensaje |

Estas clases son una **propuesta de organización**. No hay que entregarlas funcionando en el Sprint 1.

## 11. Decisiones pendientes

| Decisión | Con quién | Estado |
|---|---|---|
| Transporte: `ServerSocket` ahora y WebSocket después | Profesor y ASIR | Propuesta |
| Qué significan los «hilos» del chat: ¿conversaciones o respuestas encadenadas a un mensaje? | Coordinación y profesor | Pendiente |
| Chats privados y de grupo, o solo uno de ellos | Equipo y AD | Pendiente |
| Estructura final de `Mensaje` y de `Conversación` | AD | Pendiente |
| Comportamiento ante desconexión | Profesor y AD | Propuesta |

## 12. Validación del profesor

| Fecha | Validado por | Resultado | Comentarios |
|---|---|---|---|
| ⟨dd/mm/aaaa⟩ | ⟨profesor⟩ | ⟨Validado / Cambios solicitados⟩ | ⟨⟩ |

El profesor deja constancia con un comentario en la issue del entregable.

## 13. Comprobación del entregable

- [ ] Modelo de mensaje y de conversación explicado, con ejemplos.
- [ ] Protocolo con todos los eventos y sus errores.
- [ ] Diagrama de arquitectura y diagrama del recorrido de un mensaje.
- [ ] Reglas de concurrencia y de desconexión documentadas.
- [ ] Coherente con el modelo de datos de AD.
- [ ] Lo que es propuesta está marcado como tal.
- [ ] Validado por el profesor.
