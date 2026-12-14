import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:udit_chat/main.dart';

void main() {
  testWidgets('La pantalla de acceso se adapta a móvil y escritorio', (
    tester,
  ) async {
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    for (final size in [const Size(320, 640), const Size(1200, 800)]) {
      tester.view.physicalSize = size;
      await tester.pumpWidget(const UditChatApp());
      await tester.pump();

      expect(find.text('Un espacio para conversar.'), findsOneWidget);
      expect(find.text('Entrar al chat'), findsOneWidget);
      expect(tester.takeException(), isNull);
    }
  });

  testWidgets('Solo se entra al chat después de escribir un nombre', (
    tester,
  ) async {
    tester.view.physicalSize = const Size(320, 640);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    await tester.pumpWidget(const UditChatApp());
    await tester.tap(find.text('Entrar al chat'));
    await tester.pumpAndSettle();
    expect(find.text('Bienvenido'), findsOneWidget);

    await tester.enterText(find.byType(TextField), 'Ana');
    await tester.tap(find.text('Entrar al chat'));
    await tester.pumpAndSettle();

    expect(find.text('Chat general'), findsOneWidget);
    expect(find.text('Ana'), findsOneWidget);
    expect(find.byTooltip('Enviar mensaje'), findsOneWidget);
    expect(tester.takeException(), isNull);
  });
}
