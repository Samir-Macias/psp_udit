# 📚 Guía paso a paso: Configurar MongoDB con el Chat

> **Nota:** Esta guía es para la entrega del Reto 05. MongoDB es **opcional** para las pruebas locales (el servidor usa memoria por defecto), pero **obligatorio** para la entrega final si quieres persistencia de mensajes.

---

## 🎯 Objetivo
Conectar el servidor de chat con MongoDB Atlas (cloud) o una instancia local de MongoDB para guardar los mensajes de forma persistente.

---

## 📋 Requisitos
- Cuenta en [MongoDB Atlas](https://www.mongodb.com/cloud/atlas) (gratuita)
- O una instancia local de MongoDB instalada
- El proyecto chat compilado (`mvn clean compile`)

---

## 🚀 Paso a paso

### **OPCIÓN A: MongoDB Atlas (Recomendado - más fácil)**

#### Paso 1: Crear una cuenta en MongoDB Atlas
1. Abre https://www.mongodb.com/cloud/atlas
2. Haz clic en **"Try Free"** (arriba a la derecha)
3. Regístrate con tu correo (o usa Google/GitHub)
4. Verifica tu correo si es necesario

#### Paso 2: Crear un clúster (base de datos en la nube)
1. Una vez en el dashboard de Atlas, haz clic en **"Create a Project"**
   - Nombre del proyecto: `udit-chat` (o lo que prefieras)
   - Haz clic en **"Create Project"**

2. Luego haz clic en **"Create Deployment"**
   - Selecciona **"M0 Free Tier"** (gratuito, ilimitado)
   - Proveedor: **AWS** (por defecto, está bien)
   - Región: **Frankfurt** (eu-central-1) si eres de España, o **N. Virginia** si es USA
   - Haz clic en **"Create Deployment"**

3. Espera a que se cree (1-3 minutos). Verás:
   ```
   ✓ Deployment created!
   ```

#### Paso 3: Crear un usuario (credenciales)
1. En el panel de Atlas, ve a **"Database Access"** (menú izquierdo)
2. Haz clic en **"Add New Database User"**
   - **Username**: `udit_chat` (o lo que prefieras)
   - **Password**: genera una contraseña segura (guárdala)
     - Haz clic en el botón **"Autogenerate Secure Password"**
     - Copia la contraseña a un lugar seguro
   - **Built-in Role**: selecciona **"Atlas admin"**
   - Haz clic en **"Add User"**

#### Paso 4: Permitir acceso desde cualquier IP
1. Ve a **"Network Access"** (menú izquierdo)
2. Haz clic en **"Add IP Address"**
   - Selecciona **"Allow access from anywhere"** (0.0.0.0/0)
   - Haz clic en **"Confirm"**

   > **Nota:** En producción, deberías restringir esto a tu IP. Para desarrollo es suficiente.

#### Paso 5: Obtener la cadena de conexión (URI)
1. Ve a **"Database Deployments"** (menú izquierdo)
2. Haz clic en el botón **"Connect"** de tu clúster
3. Selecciona **"Java"** como el lenguaje
4. Verás un URI como este:
   ```
   mongodb+srv://udit_chat:<password>@cluster0.xxxxx.mongodb.net/?retryWrites=true&w=majority
   ```
5. **Sustituye** `<password>` por la contraseña que copiaste en el Paso 3
6. Copia la URI completa

---

### **OPCIÓN B: MongoDB Local**

#### Paso 1: Instalar MongoDB Community
**En macOS** (con Homebrew):
```bash
brew tap mongodb/brew
brew install mongodb-community
brew services start mongodb-community
```

**En Ubuntu/Debian**:
```bash
sudo apt-get update
sudo apt-get install -y mongodb-org
sudo systemctl start mongod
```

**En Windows**:
1. Descarga el instalador: https://www.mongodb.com/try/download/community
2. Ejecuta el instalador
3. MongoDB iniciará como servicio automáticamente

#### Paso 2: Crear el usuario (opcional pero recomendado)
```bash
# Conecta al servidor local
mongosh

# En la terminal de MongoDB:
use admin
db.createUser({
  user: "udit_chat",
  pwd: "tu_contraseña_segura",
  roles: [
    { role: "readWrite", db: "udit_chat" }
  ]
})
exit
```

#### Paso 3: Obtener la URI
Si creaste usuario:
```
mongodb://udit_chat:tu_contraseña_segura@localhost:27017/udit_chat
```

Si accedes sin credenciales (solo local, NO recomendado):
```
mongodb://localhost:27017/udit_chat
```

---

## 🔧 Configurar el servidor del chat

### Paso 1: Crear el archivo `.env` en la carpeta `chat/`
1. Ve a: `/Users/samirmacias/Desktop/Udit/ProgramacionDeServicios/psp_udit/reto05-chat-demo/chat/`
2. Copia `.env.example` a `.env`:
   ```bash
   cp .env.example .env
   ```

3. Abre `.env` en tu editor
4. Sustituye el URI por el que copiaste:
   ```
   MONGODB_URI=mongodb+srv://udit_chat:TU_CONTRASEÑA@cluster0.xxxxx.mongodb.net/?retryWrites=true&w=majority
   ```

### Paso 2: Verificar que el `.env` está en `.gitignore`
Abre `.gitignore` y comprueba que contiene:
```
.env
```

Esto asegura que tu contraseña NO se sube a GitHub.

### Paso 3: Compilar y ejecutar el servidor con MongoDB
```bash
cd /Users/samirmacias/Desktop/Udit/ProgramacionDeServicios/psp_udit/reto05-chat-demo/chat

# Compilar
mvn clean compile

# Ejecutar el servidor WebSocket (que carga MONGODB_URI)
mvn exec:java -Dexec.mainClass="es.udit.chat.ServidorWebSocket" -Dexec.args="8080"
```

Deberías ver algo como:
```
Conectado a MongoDB: udit_chat
Servidor WebSocket escuchando en el puerto 8080
```

---

## ✅ Verificar que funciona

### Opción 1: Con el cliente Python
```bash
cd /Users/samirmacias/Desktop/Udit/ProgramacionDeServicios/psp_udit/reto05-chat-demo
python3 test_websocket_client.py 8080
```

Deberías ver mensajes como:
```
✅ Lucia conectado
📤 Lucia envió: UNIRSE
📥 Lucia recibió: {"evento":"HISTORIAL"...}
```

### Opción 2: Con MongoDB Compass (interfaz gráfica)
1. Descarga MongoDB Compass: https://www.mongodb.com/products/tools/compass
2. Abre Compass
3. Haz clic en **"New Connection"**
4. Pega tu URI de MongoDB
5. Haz clic en **"Connect"**
6. Navega a: **udit_chat > mensajes**
7. Deberías ver los mensajes guardados en la colección `mensajes`

---

## 🐛 Solucionar problemas

### Problema: "No se pudo conectar a MongoDB. Revisa MONGODB_URI..."
**Soluciones:**
1. Verifica que `MONGODB_URI` esté en `.env`
2. Verifica que la contraseña sea correcta (sin caracteres especiales mal codificados)
3. Si usas MongoDB Atlas:
   - Comprueba que permitiste acceso desde cualquier IP (Network Access)
   - Espera 1-2 minutos después de crear el usuario

### Problema: "MONGODB_URI no configurada; se usará memoria sin persistencia"
**Solución:** Es normal si no tienes `.env`. Los mensajes se guardan en memoria, que es suficiente para pruebas.

### Problema: La contraseña tiene caracteres especiales (!, @, #, etc.)
**Solución:** Debe ir codificada en la URI. MongoDB Atlas lo hace automáticamente. Si la copias a mano, encódifícala: https://www.urlencoder.org/

---

## 📝 Resumen de archivos

| Archivo | Contenido | Comprometido en Git |
|---------|-----------|-------|
| `.env.example` | Template con la estructura | ✅ Sí |
| `.env` | Tus credenciales reales | ❌ NO (en `.gitignore`) |
| `src/main/java/es/udit/chat/MongoRepositorioMensajes.java` | Código para conectar con MongoDB | ✅ Sí |
| `.gitignore` | Excluye `.env` y otros archivos sensibles | ✅ Sí |

---

## 🎓 Referencia rápida
```bash
# 1. Compilar
mvn clean compile

# 2. Ejecutar servidor TCP con memoria (no necesita .env)
mvn exec:java -Dexec.mainClass="es.udit.chat.ServidorChat" -Dexec.args="8082"

# 3. Ejecutar servidor WebSocket con MongoDB (necesita .env)
mvn exec:java -Dexec.mainClass="es.udit.chat.ServidorWebSocket" -Dexec.args="8080"

# 4. Ejecutar todas las pruebas
mvn test

# 5. Ver los logs (si hay errores)
mvn exec:java -Dexec.mainClass="es.udit.chat.ServidorWebSocket" 2>&1 | tee chat.log
```

---

## ✨ ¡Listo!
Una vez configurado, el servidor guardará todos los mensajes en MongoDB. Cuando un cliente se desconecte y vuelva a conectarse, recibirá el historial completo.

**Próximo paso:** Entregar el ZIP del proyecto sin `.env`.
