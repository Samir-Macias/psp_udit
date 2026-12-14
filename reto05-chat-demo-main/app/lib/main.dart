import 'dart:convert'; // jsonEncode / jsonDecode: convertir entre texto JSON y objetos Dart

import 'package:flutter/material.dart';
import 'package:web_socket_channel/web_socket_channel.dart';

// ===== CONFIGURACIÓN: lo único que cambia al pasar a la nube =====
// En Render será algo como 'wss://tu-servicio.onrender.com'
// const String servidor = 'ws://localhost:8080';
// El servidor se elige AL COMPILAR con --dart-define. Si no se indica,
// se usa el servidor local. Así el mismo código sirve para desarrollo y para la nube.
const String servidor = String.fromEnvironment(
  'SERVIDOR',
  defaultValue: 'ws://localhost:8080',
);
const String conversacion = 'con-general';

const _fondo = Color(0xFFF3F2EF);
const _tinta = Color(0xFF292826);
const _secundario = Color(0xFF716E68);
const _borde = Color(0xFFE7E5E0);

void main() => runApp(const UditChatApp());

/// La aplicación: define el tema y la primera pantalla.
class UditChatApp extends StatelessWidget {
  const UditChatApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'UDIT Chat',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: _tinta),
        scaffoldBackgroundColor: _fondo,
        useMaterial3: true,
        inputDecorationTheme: InputDecorationTheme(
          filled: true,
          fillColor: const Color(0xFFF8F7F5),
          border: OutlineInputBorder(
            borderRadius: BorderRadius.circular(14),
            borderSide: BorderSide.none,
          ),
        ),
      ),
      home: const PantallaNombre(),
    );
  }
}

// ---------------------------------------------------------------------
// PANTALLA 1: pedir el nombre (no hay login, solo un nombre)
// ---------------------------------------------------------------------
class PantallaNombre extends StatefulWidget {
  const PantallaNombre({super.key});

  @override
  State<PantallaNombre> createState() => _PantallaNombreState();
}

class _PantallaNombreState extends State<PantallaNombre> {
  // Controla el texto que escribe el usuario en el campo.
  final _controlador = TextEditingController();

  void _entrar() {
    final nombre = _controlador.text.trim();
    if (nombre.isEmpty) return; // sin nombre no se entra
    // Navegar a la pantalla del chat pasándole el nombre.
    Navigator.push(
      context,
      MaterialPageRoute(builder: (_) => PantallaChat(nombre: nombre)),
    );
  }

  @override
  void dispose() {
    _controlador.dispose(); // liberar recursos al salir de la pantalla
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final compacto = MediaQuery.sizeOf(context).height < 700;
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: EdgeInsets.all(compacto ? 20 : 24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Container(
                    width: 52,
                    height: 52,
                    decoration: BoxDecoration(
                      color: _tinta,
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: const Icon(
                      Icons.forum_outlined,
                      color: Colors.white,
                    ),
                  ),
                  SizedBox(height: compacto ? 16 : 28),
                  Text(
                    'UDIT CHAT',
                    style: Theme.of(context).textTheme.labelMedium?.copyWith(
                      color: _secundario,
                      fontWeight: FontWeight.w700,
                      letterSpacing: 2,
                    ),
                  ),
                  SizedBox(height: compacto ? 8 : 12),
                  Text(
                    'Un espacio para conversar.',
                    style: Theme.of(context).textTheme.headlineMedium?.copyWith(
                      color: _tinta,
                      fontWeight: FontWeight.w700,
                      height: 1.15,
                    ),
                  ),
                  SizedBox(height: compacto ? 8 : 12),
                  const Text(
                    'Conecta con el grupo y comparte lo que tengas en mente.',
                    style: TextStyle(color: _secundario, height: 1.5),
                  ),
                  SizedBox(height: compacto ? 16 : 32),
                  Container(
                    padding: EdgeInsets.all(compacto ? 18 : 24),
                    decoration: BoxDecoration(
                      color: Colors.white,
                      borderRadius: BorderRadius.circular(24),
                      border: Border.all(color: _borde),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Text(
                          'Bienvenido',
                          style: Theme.of(context).textTheme.titleLarge
                              ?.copyWith(
                                fontWeight: FontWeight.w700,
                                color: _tinta,
                              ),
                        ),
                        const SizedBox(height: 8),
                        const Text(
                          'Elige el nombre con el que aparecerás en el chat.',
                          style: TextStyle(color: _secundario, height: 1.4),
                        ),
                        SizedBox(height: compacto ? 16 : 24),
                        TextField(
                          controller: _controlador,
                          textCapitalization: TextCapitalization.words,
                          decoration: const InputDecoration(
                            labelText: 'Tu nombre',
                            prefixIcon: Icon(Icons.person_outline),
                          ),
                          onSubmitted: (_) => _entrar(),
                        ),
                        SizedBox(height: compacto ? 10 : 16),
                        FilledButton.icon(
                          onPressed: _entrar,
                          style: FilledButton.styleFrom(
                            backgroundColor: _tinta,
                            foregroundColor: Colors.white,
                            padding: EdgeInsets.symmetric(
                              vertical: compacto ? 14 : 18,
                            ),
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(14),
                            ),
                          ),
                          icon: const Icon(
                            Icons.arrow_forward_rounded,
                            size: 20,
                          ),
                          label: const Text('Entrar al chat'),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

// ---------------------------------------------------------------------
// PANTALLA 2: el chat
// ---------------------------------------------------------------------
class PantallaChat extends StatefulWidget {
  final String nombre;
  const PantallaChat({super.key, required this.nombre});

  @override
  State<PantallaChat> createState() => _PantallaChatState();
}

class _PantallaChatState extends State<PantallaChat> {
  WebSocketChannel? _canal; // la conexión con el servidor
  final _texto = TextEditingController();
  // Cada mensaje es un Map con: id, conversacionId, emisorId, texto, enviadoEn
  final List<Map<String, dynamic>> _mensajes = [];
  String _estado = 'Conectando...';

  @override
  void initState() {
    super.initState();
    _conectar(); // al abrir la pantalla, nos conectamos
  }

  Future<void> _conectar() async {
    try {
      final canal = WebSocketChannel.connect(Uri.parse(servidor));
      await canal.ready; // esperamos a que la conexión esté realmente abierta
      if (!mounted) {
        // si el usuario salió mientras esperábamos, cerramos
        canal.sink.close();
        return;
      }
      _canal = canal;
      setState(() => _estado = 'Conectado');

      // Cada mensaje que llegue del servidor se procesa en _alRecibir.
      canal.stream.listen(
        _alRecibir,
        onDone: () {
          if (mounted) setState(() => _estado = 'Desconectado');
        },
      );

      // Primer mensaje del protocolo: UNIRSE (el mismo JSON que en la página HTML).
      canal.sink.add(
        jsonEncode({
          'evento': 'UNIRSE',
          'conversacionId': conversacion,
          'usuarioId': widget.nombre,
        }),
      );
    } catch (e) {
      if (mounted) setState(() => _estado = 'No se pudo conectar al servidor');
    }
  }

  /// Llega una línea del servidor: miramos su "evento" y actuamos.
  void _alRecibir(dynamic dato) {
    final datos = jsonDecode(dato as String) as Map<String, dynamic>;
    switch (datos['evento']) {
      case 'HISTORIAL': // al entrar: los últimos mensajes guardados en MongoDB
        setState(() {
          _mensajes
            ..clear()
            ..addAll((datos['mensajes'] as List).cast<Map<String, dynamic>>());
        });
      case 'MENSAJE': // un mensaje nuevo en tiempo real
        setState(() => _mensajes.add(datos['mensaje'] as Map<String, dynamic>));
      case 'ERROR': // el servidor rechazó algo: se lo mostramos al usuario
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('${datos['codigo']}: ${datos['mensaje']}')),
        );
    }
  }

  void _enviar() {
    final texto = _texto.text.trim();
    if (texto.isEmpty || _canal == null) return;
    // Segundo mensaje del protocolo: ENVIAR. El servidor pone id, emisor y fecha.
    _canal!.sink.add(
      jsonEncode({
        'evento': 'ENVIAR',
        'conversacionId': conversacion,
        'texto': texto,
      }),
    );
    _texto.clear();
  }

  @override
  void dispose() {
    _canal?.sink.close(); // cerrar la conexión al salir
    _texto.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        backgroundColor: _fondo,
        foregroundColor: _tinta,
        titleSpacing: 0,
        title: const Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Conversación', style: TextStyle(fontWeight: FontWeight.w700)),
            Text(
              'UDIT CHAT',
              style: TextStyle(
                color: _secundario,
                fontSize: 10,
                fontWeight: FontWeight.w700,
                letterSpacing: 1.5,
              ),
            ),
          ],
        ),
      ),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 900),
          child: Column(
            children: [
              Container(
                margin: const EdgeInsets.fromLTRB(16, 8, 16, 0),
                padding: const EdgeInsets.symmetric(
                  horizontal: 18,
                  vertical: 14,
                ),
                decoration: BoxDecoration(
                  color: Colors.white,
                  border: Border.all(color: _borde),
                  borderRadius: BorderRadius.circular(18),
                ),
                child: Row(
                  children: [
                    Container(
                      width: 42,
                      height: 42,
                      decoration: BoxDecoration(
                        color: _fondo,
                        borderRadius: BorderRadius.circular(13),
                      ),
                      child: const Icon(Icons.forum_outlined, color: _tinta),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text(
                            'Chat general',
                            style: TextStyle(
                              fontWeight: FontWeight.w700,
                              color: _tinta,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            _estado,
                            style: const TextStyle(
                              color: _secundario,
                              fontSize: 12,
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 8),
                    Flexible(
                      child: Text(
                        widget.nombre,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: const TextStyle(
                          color: _secundario,
                          fontSize: 12,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
              // La lista invertida mantiene el mensaje más reciente abajo.
              Expanded(
                child: _mensajes.isEmpty
                    ? const Center(
                        child: Padding(
                          padding: EdgeInsets.all(24),
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(
                                Icons.chat_bubble_outline,
                                color: _secundario,
                                size: 34,
                              ),
                              SizedBox(height: 14),
                              Text(
                                'Aquí empieza la conversación',
                                textAlign: TextAlign.center,
                                style: TextStyle(
                                  color: _tinta,
                                  fontWeight: FontWeight.w700,
                                ),
                              ),
                              SizedBox(height: 6),
                              Text(
                                'Los mensajes del grupo aparecerán aquí.',
                                textAlign: TextAlign.center,
                                style: TextStyle(color: _secundario),
                              ),
                            ],
                          ),
                        ),
                      )
                    : ListView.builder(
                        reverse: true,
                        padding: const EdgeInsets.symmetric(
                          horizontal: 20,
                          vertical: 24,
                        ),
                        itemCount: _mensajes.length,
                        itemBuilder: (context, i) {
                          final m = _mensajes[_mensajes.length - 1 - i];
                          final mio = m['emisorId'] == widget.nombre;
                          return Align(
                            alignment: mio
                                ? Alignment.centerRight
                                : Alignment.centerLeft,
                            child: ConstrainedBox(
                              constraints: const BoxConstraints(maxWidth: 480),
                              child: Container(
                                margin: const EdgeInsets.only(bottom: 12),
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 16,
                                  vertical: 12,
                                ),
                                decoration: BoxDecoration(
                                  color: mio ? _tinta : Colors.white,
                                  borderRadius: BorderRadius.circular(18),
                                  border: mio
                                      ? null
                                      : Border.all(color: _borde),
                                ),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  mainAxisSize: MainAxisSize.min,
                                  children: [
                                    if (!mio) ...[
                                      Text(
                                        m['emisorId'] as String,
                                        style: const TextStyle(
                                          color: _secundario,
                                          fontWeight: FontWeight.w700,
                                          fontSize: 12,
                                        ),
                                      ),
                                      const SizedBox(height: 4),
                                    ],
                                    Text(
                                      m['texto'] as String,
                                      style: TextStyle(
                                        color: mio ? Colors.white : _tinta,
                                        height: 1.4,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          );
                        },
                      ),
              ),
              SafeArea(
                child: Container(
                  margin: const EdgeInsets.fromLTRB(16, 0, 16, 12),
                  padding: const EdgeInsets.all(8),
                  decoration: BoxDecoration(
                    color: Colors.white,
                    border: Border.all(color: _borde),
                    borderRadius: BorderRadius.circular(20),
                  ),
                  child: Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: _texto,
                          decoration: const InputDecoration(
                            hintText: 'Escribe un mensaje...',
                            fillColor: Colors.white,
                          ),
                          onSubmitted: (_) => _enviar(),
                        ),
                      ),
                      IconButton.filled(
                        onPressed: _enviar,
                        tooltip: 'Enviar mensaje',
                        style: IconButton.styleFrom(
                          backgroundColor: _tinta,
                          foregroundColor: Colors.white,
                          padding: const EdgeInsets.all(14),
                        ),
                        icon: const Icon(Icons.arrow_upward_rounded),
                      ),
                    ],
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
