#!/usr/bin/env python3
"""
Cliente WebSocket para probar el servidor de chat.
Uso: python3 test_websocket_client.py <nombre> [puerto]
"""
import asyncio
import websockets
import json
import sys

async def test_client(nombre, puerto=8080):
    uri = f"ws://localhost:{puerto}"
    conversacion = "con-general"
    
    print(f"👤 Cliente {nombre} conectando a {uri}...")
    
    try:
        async with websockets.connect(uri) as websocket:
            print(f"✅ {nombre} conectado")
            
            # Unirse a la conversación
            mensaje_unir = {
                "evento": "UNIRSE",
                "conversacionId": conversacion,
                "usuarioId": nombre
            }
            await websocket.send(json.dumps(mensaje_unir))
            print(f"📤 {nombre} envió: UNIRSE")
            
            # Recibir historial
            respuesta = await websocket.recv()
            print(f"📥 {nombre} recibió: {respuesta[:100]}...")
            
            # Enviar un mensaje
            await asyncio.sleep(0.5)
            mensaje_enviar = {
                "evento": "ENVIAR",
                "conversacionId": conversacion,
                "texto": f"Hola, soy {nombre} por WebSocket"
            }
            await websocket.send(json.dumps(mensaje_enviar))
            print(f"📤 {nombre} envió: ENVIAR")
            
            # Recibir confirmación
            respuesta = await websocket.recv()
            print(f"📥 {nombre} recibió confirmación: {respuesta[:80]}...")
            
            await asyncio.sleep(1)
            print(f"✅ {nombre} se desconecta")
            
    except Exception as e:
        print(f"❌ Error en {nombre}: {e}")

async def main():
    puerto = int(sys.argv[2]) if len(sys.argv) > 2 else 8080
    
    # Lanzar múltiples clientes simultáneamente
    await asyncio.gather(
        test_client("Maria", puerto),
        test_client("Carlos", puerto),
        test_client("Lucia", puerto),
    )

if __name__ == "__main__":
    asyncio.run(main())
