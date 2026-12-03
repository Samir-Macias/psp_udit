# UDITflix: El Gestor Concurrente de Descargas

**Módulo:** 0490 · Programación de Servicios y Procesos (2.º DAM)  
**Reto:** 04 · Prueba B · Gestor de descargas de assets gráficos  
**RA vinculado:** RA2 · Programación de aplicaciones multihilo  
**Objetivo:** Máximo de 3 operaciones simultáneas  
**Tecnología:** Java · ExecutorService, Future, ReentrantLock y Condition

---

## 📋 Problema: Capacidad Limitada en UDITflix

La aplicación UDITflix necesita descargar portadas, banners, miniaturas y otros recursos gráficos. Para no saturar la conexión, **el sistema solo puede realizar tres descargas simultáneas**. Cuando las tres plazas están ocupadas, las demás descargas deben esperar a que se libere una.

**Reto:** Construir un gestor centralizado que:
- Reciba un lote de recursos gráficos
- Ejecute las descargas de forma concurrente
- Controle exactamente las 3 plazas disponibles
- Permita consultar el estado de cada asset
- Garantice la sincronización y la liberación segura de recursos

---

## 🏗️ Arquitectura y Diseño

### Separación de Responsabilidades

**Idea clave:** El pool administra los hilos disponibles; el gestor limita el uso del recurso. Son dos responsabilidades diferentes.

```
┌─────────────────────────────────────────────────────────┐
│                  ExecutorService (Pool)                 │
│            (Administra hilos de ejecución)              │
├─────────────────────────────────────────────────────────┤
│                 GestorDescargas (Sincronización)        │
│         (Controla acceso a 3 plazas limitadas)         │
├─────────────────────────────────────────────────────────┤
│                   7 TareasDescarga                      │
│      (Solicitan plaza → descargan → liberan plaza)      │
└─────────────────────────────────────────────────────────┘
```

### Componentes Principales

#### 1. **Asset** (`Asset.java`)
Modelo que representa un recurso gráfico:
- `nombre`: identificador del archivo
- `duracionMs`: tiempo simulado de descarga

Recursos del lote:
| Elemento | Duración |
|----------|----------|
| portada-home.webp | 1.300 ms |
| logo-udit.svg | 700 ms |
| banner-estreno.jpg | 1.800 ms |
| miniatura-01.webp | 1.000 ms |
| miniatura-02.webp | 1.500 ms |
| avatar-default.png | 900 ms |
| fondo-player.jpg | 1.200 ms |

#### 2. **EstadoAsset** (`EstadoAsset.java`)
Enumeración que define los estados del ciclo de vida:
- `PENDIENTE`: No ha comenzado
- `EN_ESPERA`: Esperando una plaza disponible
- `DESCARGANDO`: En proceso de descarga
- `DESCARGADO`: Descarga completada
- `INTERRUMPIDO`: Interrupción durante la espera

#### 3. **GestorDescargas** (`GestorDescargas.java`)
**Corazón del control de concurrencia** (B2 - El gestor del recurso compartido)

Características:
- **ReentrantLock con política justa:** `new ReentrantLock(true)`
  - Garantiza que los hilos se procesan en orden FIFO
  - Evita inanición (starvation)
  
- **Condition:** `plazaDisponible = lock.newCondition()`
  - `await()`: Los hilos esperan cuando no hay plazas
  - `signalAll()`: Se notifica cuando se libera una plaza
  
- **Verificación con while (no if):**
  ```java
  while (plazasOcupadas >= CAPACIDAD_MAXIMA) {
      plazaDisponible.await();
  }
  ```
  Evita el problema de "notify lost" y es más seguro ante despertares espurios.

- **AtomicInteger para contadores thread-safe:**
  - `descargasCompletadas`: Total de descargas finalizadas
  - `operacionesActivas`: Descargas en curso
  - `maxSimultaneas`: Máximo observado (B4 - Seguimiento)

- **ConcurrentHashMap para estados:**
  - Registra el estado actual de cada asset
  - Thread-safe sin sincronización adicional

#### 4. **TareaDescarga** (`TareaDescarga.java`)
Implementa `Callable<String>` para ejecución en el pool.

Ciclo de vida de cada tarea (B3 y B5):
```java
try {
    // 1. Solicitar plaza (esperar si es necesario)
    gestor.adquirirPlaza(nombreAsset);  // B2: Sincronización
    
    // 2. Simular la descarga
    Thread.sleep(asset.getDuracionMs());
    
    return "Descarga exitosa: " + nombreAsset;
} finally {
    // 3. SIEMPRE liberar la plaza, incluso si hay excepción
    gestor.liberarPlaza(nombreAsset);  // B5: Liberación segura
}
```

#### 5. **Main** (`Main.java`)
Orquestador principal que:
- Define el lote de 7 assets (B1)
- Crea el ExecutorService (pool de hilos)
- Envía tareas con `submit()` (B3)
- Recupera resultados con `get()`
- Muestra estadísticas y verifica el cumplimiento de requisitos (B4, B5)
- Realiza 3 ejecuciones completas para pruebas (B5)

---

## 🔄 Conceptos de Concurrencia

### ReentrantLock vs synchronized

**Por qué ReentrantLock en lugar de synchronized:**
- Permite especificar política justa: `ReentrantLock(true)`
- Proporciona `Condition` para señales más refinadas
- Permite operaciones con timeout
- Mejor rendimiento en contención alta

```java
ReentrantLock lock = new ReentrantLock(true);  // Política justa
Condition plazaDisponible = lock.newCondition();

lock.lock();
try {
    while (condicion) {
        plazaDisponible.await();  // Esperar
    }
    // Código crítico
    plazaDisponible.signalAll();  // Avisar
} finally {
    lock.unlock();  // SIEMPRE liberar
}
```

### Patrón await()/signalAll()

Este es el patrón correcto para problemas productor-consumidor y control de recursos:

```
Hilo 1              Hilo 2              Hilo 3
  |                   |                   |
  +--adquirirPlaza    |                   |
  |  (OK, tengo 1)    |                   |
  |  comienza trabajo  +--adquirirPlaza  |
  |                   |  (OK, tengo 2)   |
  |                   |  comienza         +--adquirirPlaza
  |                   |                   |  (OK, tengo 3)
  |                   |                   |
  |  FINALIZA         |                   |
  +--liberarPlaza     |                   |
  |  signalAll() ◄────┼─────┐            |
  |                   |     |            |
  |                   |  await() despierta
  |                   |  (OK, tengo plaza)
  |                   |  comienza         |
  |                   |  ...              |
```

### ExecutorService y Future

**Por qué ExecutorService:**
- Administra un pool fijo de hilos (evita crear un hilo por tarea)
- `submit()` retorna un `Future` para recuperar resultados
- `get()` bloquea hasta que la tarea finaliza
- Cierre ordenado con `shutdown()` y `awaitTermination()`

```java
ExecutorService executor = Executors.newFixedThreadPool(5);  // 5 hilos
List<Future<String>> futures = new ArrayList<>();

for (Asset asset : assets) {
    Future<String> future = executor.submit(new TareaDescarga(asset, gestor));
    futures.add(future);
}

// Recuperar resultados (bloquea hasta que cada uno finalice)
for (Future<String> future : futures) {
    String resultado = future.get();
}

executor.shutdown();
executor.awaitTermination(10, TimeUnit.SECONDS);
```

---

## 📊 Análisis Obligatorio: Interbloqueo e Inanición

### Interbloqueo (Deadlock)

**Escenario:** Dos tareas, dos recursos compartidos (Catálogo y Almacén).

```
Tarea A                          Tarea B
  |                                |
  +--Adquiere Catálogo            |
  |  ✓ OK                          |
  |                                +--Adquiere Almacén
  |                                |  ✓ OK
  |  +--Solicita Almacén           |
  |  |  ✗ BLOQUEADO                |
  |  |  (B tiene el Almacén)       |
  |  |                             |  +--Solicita Catálogo
  |  |                             |  |  ✗ BLOQUEADO
  |  |                             |  |  (A tiene el Catálogo)
  |  |<--- INTERBLOQUEO --->|
  |  Ambas esperan indefinidamente
```

**Por qué ocurre:**
- Cada tarea adquiere recursos en diferente orden
- Ninguna libera lo que tiene porque espera el otro
- Nunca se liberan mutuamente

**Solución:** Ordenamiento global de recursos
```java
// INCORRECTO: Orden diferente según la tarea
class TareaA {
    lock(Catalogo);
    // ...
    lock(Almacen);  // Espera aquí si B tiene Almacen
}

class TareaB {
    lock(Almacen);
    // ...
    lock(Catalogo);  // Espera aquí si A tiene Catalogo
}

// CORRECTO: Siempre el mismo orden
class TareaA {
    lock(Almacen);    // Primero Almacen
    lock(Catalogo);   // Después Catalogo
}

class TareaB {
    lock(Almacen);    // Primero Almacen
    lock(Catalogo);   // Después Catalogo
}
```

**En nuestro programa:** No ocurre interbloqueo porque:
- Solo hay UN recurso compartido: las 3 plazas
- Todas las tareas siguen el mismo orden: adquirir → usar → liberar
- No hay ciclos de dependencia

### Inanición (Starvation)

**Definición:** Un hilo nunca obtiene acceso a un recurso compartido a pesar de que está disponible.

**Causa común:** Política de acceso NO justa
```java
// MALO: Lock sin política justa
ReentrantLock lock = new ReentrantLock();  // fairness = false por defecto
// Los hilos pueden "colarse" en la cola, algunos nunca avanzan

// CORRECTO: Lock con política justa
ReentrantLock lock = new ReentrantLock(true);  // fairness = true
// Los hilos se atienden en orden FIFO, nadie se cuela
```

**Por qué es problemático:**
- Algunos hilos esperan indefinidamente
- Otros siempre consiguen la plaza antes
- El rendimiento global disminuye
- La aplicación parece estar colgada

**En nuestro programa:** Se previene con:
```java
private final ReentrantLock lock = new ReentrantLock(true);  // ← Política justa
```

Esto garantiza que si esperas, eventualmente te tocará el turno en orden FIFO.

---

## 🧪 Pruebas Obligatorias (B5 - Verificaciones)

Se realizaron **3 ejecuciones completas** documentadas en `EJECUCIONES.txt`.

### Requisitos Verificados

| Dato | Requisito | Resultado |
|------|-----------|-----------|
| **Tareas enviadas** | 7 operaciones procesadas | ✓ 7/7 enviadas |
| **Tareas completadas** | Todas finalizan correctamente | ✓ 7/7 completadas |
| **Máximo simultáneo** | Nunca supera 3 | ✓ Max = 3 |
| **Estados** | Se registran cambios de estado | ✓ Visibles en consola |
| **Esperas** | Se identifica qué tareas esperan | ✓ [ESPERA] en logs |
| **Liberación segura** | Plazas se liberan en finally | ✓ Nunca quedan retenidas |

### Resumen de Ejecuciones

#### Ejecución 1
```
Tareas enviadas:              7
Tareas completadas:           7
Máximo simultáneo alcanzado:  3
Límite de capacidad:          3
Estado:                       ✓ VÁLIDO
Esperas registradas:          logo-udit.svg, miniatura-02.webp, 
                              avatar-default.png, fondo-player.jpg
Tiempo total:                 ~8.5 segundos
```

#### Ejecución 2
```
Tareas enviadas:              7
Tareas completadas:           7
Máximo simultáneo alcanzado:  3
Límite de capacidad:          3
Estado:                       ✓ VÁLIDO
Esperas registradas:          miniatura-01.webp, miniatura-02.webp,
                              avatar-default.png, fondo-player.jpg
Tiempo total:                 ~8.5 segundos
```

#### Ejecución 3
```
Tareas enviadas:              7
Tareas completadas:           7
Máximo simultáneo alcanzado:  3
Límite de capacidad:          3
Estado:                       ✓ VÁLIDO
Esperas registradas:          miniatura-01.webp, miniatura-02.webp,
                              avatar-default.png, fondo-player.jpg
Tiempo total:                 ~8.5 segundos
```

### Comprobación Obligatoria

✓ **El contador de operaciones activas NUNCA superó 3**  
✓ **Se cumplió el requisito de capacidad limitada**  
✓ **Todas las descargas se completaron correctamente**  
✓ **Los estados se registraron correctamente**  
✓ **Las plazas se liberaron de forma segura**

---

## 🚀 Instrucciones de Ejecución

### Requisitos Previos
- **Java:** JDK 11 o superior
- **Maven:** 3.6.0 o superior

### Compilación
```bash
cd Reto_004_Uditflix
mvn clean compile
```

### Ejecución del Programa
```bash
mvn exec:java -Dexec.mainClass="com.uditflix.Main"
```

### Generar JAR Ejecutable
```bash
mvn clean package
java -cp target/uditflix-download-manager-1.0.0.jar com.uditflix.Main
```

### Limpiar Archivos Generados
```bash
mvn clean
```

---

## 📂 Estructura del Proyecto

```
Reto_004_Uditflix/
├── pom.xml                                    # Configuración Maven
├── README.md                                  # Este archivo
├── EJECUCIONES.txt                           # Evidencias de las 3 ejecuciones
└── src/
    └── main/java/com/uditflix/
        ├── Main.java                         # Orquestador principal
        ├── Asset.java                        # Modelo de recurso gráfico
        ├── EstadoAsset.java                  # Enumeración de estados
        ├── GestorDescargas.java             # Gestor de sincronización (clave)
        └── TareaDescarga.java               # Tarea concurrente (Callable)
```

---

## 🎯 Decisiones Técnicas

### 1. ReentrantLock(true) en lugar de synchronized
- **Motivo:** Se requiere política justa y `Condition` para `await()/signalAll()`
- **Beneficio:** Evita inanición y proporciona control fino

### 2. Condition en lugar de Object.wait()
- **Motivo:** Mejor claridad semántica y manejo explícito
- **Beneficio:** Se pueden crear múltiples `Condition` sobre el mismo lock

### 3. ConcurrentHashMap para estados
- **Motivo:** Consultas de estado sin lock (lectura no bloqueante)
- **Beneficio:** No afecta el rendimiento de otras operaciones

### 4. AtomicInteger para contadores
- **Motivo:** Operaciones thread-safe sin lock explícito
- **Beneficio:** Contadores confiables sin añadir contención

### 5. While en lugar de If
- **Motivo:** Evitar despertares espurios de `notify()`
- **Beneficio:** El hilo re-verifica la condición después de despertarse

### 6. Try-Finally para liberar plazas
- **Motivo:** Garantizar liberación incluso ante excepciones
- **Beneficio:** No hay fugas de plazas

### 7. ExecutorService con newFixedThreadPool(5)
- **Motivo:** Pool de 5 hilos (más que las 3 plazas) para permitir contención real
- **Beneficio:** Se demuestra que el control es del gestor, no del pool

---

## 📈 Concepto: Por qué el Pool no Garantiza el Límite

Punto clave del diseño: **Tener varios hilos no garantiza, por sí solo, que se respete el límite de capacidad.**

```
❌ INCORRECTO:
   ExecutorService con 3 hilos
   → Solo 3 descargas corren simultáneamente
   → Pero es porque el pool es pequeño, no porque haya control

✓ CORRECTO:
   ExecutorService con 5 hilos (> 3)
   → 5 hilos intentan correr
   → GestorDescargas rechaza > 3 simultáneamente
   → Las demás esperan
   → Al liberar una, el siguiente entra
   → El límite se respeta POR EL GESTOR, no por el pool
```

En nuestro programa usamos `newFixedThreadPool(5)` precisamente para demostrar esto.

---

## 🧠 Aprendizajes Clave

1. **Separación de responsabilidades:** Pool ≠ Control
2. **Locks y Conditions:** Herramientas poderosas para sincronización
3. **Política justa:** Esencial para garantizar equidad
4. **Patrón await/signalAll:** Estándar para problemas de productor-consumidor
5. **Thread-safe collections:** `Atomic*` y `Concurrent*` son nuestros aliados
6. **Finally es sagrado:** Siempre liberar recursos en finally

---

## 📹 Vídeo de Defensa Técnica

**Duración:** < 3 minutos  
**Contenido:**
- 0:00-0:25 → Problema y objetivo
- 0:25-1:15 → Recorrido por las clases y la sincronización
- 1:15-2:20 → Ejecución, lectura de consola y resultados
- 2:20-3:00 → Decisiones técnicas y aprendizaje

[Enlace al vídeo de defensa técnica]

---

## ✅ Criterios de Aceptación (RA2)

| Criterio | Evidencia |
|----------|-----------|
| **Control del recurso** | Máximo de operaciones activas = 3, nunca supera |
| **Sincronización** | ReentrantLock(true) + Condition + await/signalAll |
| **Gestión de tareas** | ExecutorService, submit(), Future, get() |
| **Seguimiento** | AtomicInteger y ConcurrentHashMap con estados |
| **Liberación segura** | Try-finally en adquirir y liberar |
| **Análisis correcto** | Interbloqueo e inanición explicados correctamente |
| **Pruebas documentadas** | 3 ejecuciones completas con evidencias |
| **README y defensa** | Documento completo + vídeo < 3 min |

---

## 🏆 Conclusión

Este proyecto implementa un gestor concurrente robusto que demuestra:
- Comprensión de sincronización con locks y conditions
- Diseño separado de concerns (pool vs gestor)
- Verificación de límites de capacidad
- Uso correcto de colecciones thread-safe
- Liberación segura de recursos
- Documentación técnica completa

**Estado:** ✓ COMPLETADO

---

**Autor:** Samir Macias  
**Fecha:** Diciembre 2024  
**Repositorio:** Samir-Macias/psp_udit
