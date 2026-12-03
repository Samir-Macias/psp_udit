package com.uditflix;

import java.util.concurrent.Callable;

/**
 * Tarea de descarga concurrente.
 * Implementa Callable para ser enviada al ExecutorService.
 * 
 * El ciclo de vida es:
 * 1. Solicitar una plaza al gestor (esperar si es necesario)
 * 2. Simular la descarga con Thread.sleep()
 * 3. Liberar la plaza en un bloque finally
 */
public class TareaDescarga implements Callable<String> {
    private final Asset asset;
    private final GestorDescargas gestor;

    public TareaDescarga(Asset asset, GestorDescargas gestor) {
        this.asset = asset;
        this.gestor = gestor;
    }

    @Override
    public String call() throws InterruptedException {
        String nombreAsset = asset.getNombre();
        
        try {
            // Paso 1: Adquirir una plaza (esperar si es necesario)
            gestor.adquirirPlaza(nombreAsset);
            
            // Paso 2: Simular la descarga
            System.out.println("[DESCARGA] " + nombreAsset + " comienza descarga (" + asset.getDuracionMs() + "ms)");
            Thread.sleep(asset.getDuracionMs());
            System.out.println("[COMPLETA] " + nombreAsset + " descarga completada");
            
            return "Descarga exitosa: " + nombreAsset;
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            gestor.establecerEstado(nombreAsset, EstadoAsset.INTERRUMPIDO);
            throw e;
        } finally {
            // Paso 3: Liberar la plaza (SIEMPRE, incluso si hay excepción)
            gestor.liberarPlaza(nombreAsset);
        }
    }
}
