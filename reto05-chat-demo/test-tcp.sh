#!/bin/bash
# Script de prueba del servidor TCP del chat con múltiples clientes

PROJECT_DIR="/Users/samirmacias/Desktop/Udit/ProgramacionDeServicios/psp_udit/reto05-chat-demo/chat"
PORT=8082

echo "🚀 Iniciando servidor TCP en puerto $PORT..."
cd "$PROJECT_DIR"

# Compilar si es necesario
mvn clean package -DskipTests -q 2>/dev/null

# Iniciar el servidor en background
java -cp target/classes:$(mvn dependency:build-classpath -q -Dmdep.outputFile=/dev/stdout) es.udit.chat.ServidorChat $PORT &
SERVER_PID=$!
sleep 2

echo "✅ Servidor iniciado (PID: $SERVER_PID)"
echo ""

# Función para simular un cliente
cliente() {
    local nombre=$1
    local puerto=$2
    local conversacion="con-general"
    
    echo "👤 Conectando cliente: $nombre"
    {
        echo "{\"evento\":\"UNIRSE\",\"conversacionId\":\"$conversacion\",\"usuarioId\":\"$nombre\"}"
        sleep 0.5
        echo "{\"evento\":\"ENVIAR\",\"conversacionId\":\"$conversacion\",\"texto\":\"Hola, soy $nombre\"}"
        sleep 1
        echo "{\"evento\":\"ENVIAR\",\"conversacionId\":\"$conversacion\",\"texto\":\"¿Alguien me escucha?\"}"
        sleep 2
    } | nc -w 3 localhost $puerto
    echo "✅ Cliente $nombre desconectado"
}

echo "📡 Lanzando 3 clientes simultáneamente..."
cliente "María" $PORT &
sleep 0.3
cliente "Carlos" $PORT &
sleep 0.3
cliente "Lucía" $PORT &

wait

echo ""
echo "✅ Prueba completada"
echo "🛑 Deteniendo servidor..."
kill $SERVER_PID 2>/dev/null
wait $SERVER_PID 2>/dev/null

echo "✅ Servidor detenido"
