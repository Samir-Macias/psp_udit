package com.uditflix;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Clase principal que orquesta el gestor de descargas concurrentes.
 * 
 * El flujo es:
 * 1. Definir los 7 assets con sus duraciones simuladas
 * 2. Crear el gestor centralizado de descargas
 * 3. Crear un ExecutorService (pool de hilos)
 * 4. Enviar las 7 tareas al pool con submit()
 * 5. Recuperar resultados con get()
 * 6. Mostrar resumen con estadísticas de concurrencia
 */
public class Main {
    
    public static void main(String[] args) {
        System.out.println("╔════════════════════════════════════════════════════════╗");
        System.out.println("║         UDITFLIX - Gestor de Descargas Concurrentes   ║");
        System.out.println("║           Límite: 3 operaciones simultáneas            ║");
        System.out.println("╚════════════════════════════════════════════════════════╝\n");
        
        // Ejecuciones múltiples para pruebas
        for (int ejecucion = 1; ejecucion <= 3; ejecucion++) {
            System.out.println("\n" + "═".repeat(60));
            System.out.println("EJECUCIÓN " + ejecucion);
            System.out.println("═".repeat(60) + "\n");
            
            ejecutarDescargasConManejo();
            
            if (ejecucion < 3) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private static void ejecutarDescargasConManejo() {
        // B1: Definir el lote de 7 assets
        List<Asset> assets = crearLoteAssets();
        
        // B2: Crear el gestor centralizado
        GestorDescargas gestor = new GestorDescargas();
        
        // B3: Administrar tareas con ExecutorService
        ExecutorService executor = Executors.newFixedThreadPool(5);
        List<Future<String>> futures = new ArrayList<>();
        
        System.out.println("[INICIO] Enviando " + assets.size() + " tareas al pool...\n");
        
        // Enviar cada tarea con submit()
        for (Asset asset : assets) {
            TareaDescarga tarea = new TareaDescarga(asset, gestor);
            Future<String> future = executor.submit(tarea);
            futures.add(future);
        }
        
        // Recuperar resultados con get()
        System.out.println("\n[ESPERANDO] Recopilando resultados...\n");
        int resultadosExitosos = 0;
        for (int i = 0; i < futures.size(); i++) {
            try {
                String resultado = futures.get(i).get();
                resultadosExitosos++;
            } catch (Exception e) {
                System.err.println("Error en tarea " + (i + 1) + ": " + e.getMessage());
            }
        }
        
        // Cerrar el pool y esperar finalización
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS)) {
                System.out.println("[ALERTA] El executor no terminó en el tiempo esperado");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        // B4 y B5: Mostrar resultados y verificaciones obligatorias
        mostrarResumen(gestor, assets, resultadosExitosos);
    }

    private static List<Asset> crearLoteAssets() {
        List<Asset> assets = new ArrayList<>();
        assets.add(new Asset("portada-home.webp", 1300));
        assets.add(new Asset("logo-udit.svg", 700));
        assets.add(new Asset("banner-estreno.jpg", 1800));
        assets.add(new Asset("miniatura-01.webp", 1000));
        assets.add(new Asset("miniatura-02.webp", 1500));
        assets.add(new Asset("avatar-default.png", 900));
        assets.add(new Asset("fondo-player.jpg", 1200));
        return assets;
    }

    private static void mostrarResumen(GestorDescargas gestor, List<Asset> assets, int exitosas) {
        System.out.println("\n╔════════════════════════════════════════════════════════╗");
        System.out.println("║                      RESUMEN FINAL                     ║");
        System.out.println("╚════════════════════════════════════════════════════════╝\n");
        
        System.out.println("📊 ESTADÍSTICAS DE EJECUCIÓN:");
        System.out.println("   • Tareas enviadas:           " + assets.size());
        System.out.println("   • Tareas completadas:        " + exitosas);
        System.out.println("   • Máximo simultáneo alcanzado: " + gestor.obtenerMaxSimultaneas());
        System.out.println("   • Límite de capacidad:        3");
        
        // B5: Verificación obligatoria
        boolean validoMaximo = gestor.obtenerMaxSimultaneas() <= 3;
        String estadoMaximo = validoMaximo ? "✓ VÁLIDO" : "✗ INVÁLIDO";
        System.out.println("   • Estado:                   " + estadoMaximo);
        
        System.out.println("\n📋 ESTADOS FINALES DE ASSETS:");
        gestor.obtenerEstados().forEach((nombre, estado) -> {
            System.out.println("   • " + String.format("%-25s", nombre) + " → " + estado.getDescripcion());
        });
        
        // Verificación de integridad
        System.out.println("\n✓ COMPROBACIÓN OBLIGATORIA:");
        if (validoMaximo) {
            System.out.println("   ✓ El contador de operaciones activas NUNCA superó 3");
            System.out.println("   ✓ Se cumplió el requisito de capacidad limitada");
        } else {
            System.out.println("   ✗ ERROR: Se superó el límite de 3 operaciones simultáneas!");
        }
        
        System.out.println();
    }
}
