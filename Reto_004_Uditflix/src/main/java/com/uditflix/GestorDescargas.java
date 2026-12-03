package com.uditflix;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Gestor centralizado que controla exactamente 3 plazas disponibles para descargas.
 * Utiliza ReentrantLock con política justa y Condition para sincronización.
 * 
 * Este gestor protege el recurso compartido (las plazas disponibles) y garantiza
 * que nunca más de 3 descargas ocurran simultáneamente.
 */
public class GestorDescargas {
    private static final int CAPACIDAD_MAXIMA = 3;
    
    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition plazaDisponible = lock.newCondition();
    private int plazasOcupadas = 0;
    
    private final AtomicInteger descargasCompletadas = new AtomicInteger(0);
    private final AtomicInteger operacionesActivas = new AtomicInteger(0);
    private final AtomicInteger maxSimultaneas = new AtomicInteger(0);
    
    private final ConcurrentHashMap<String, EstadoAsset> estadosAssets = new ConcurrentHashMap<>();

    /**
     * Intenta adquirir una plaza. Si no hay disponibles, espera hasta que se libere una.
     * 
     * @param nombreAsset nombre del asset que solicita una plaza
     * @throws InterruptedException si el hilo es interrumpido mientras espera
     */
    public void adquirirPlaza(String nombreAsset) throws InterruptedException {
        lock.lock();
        try {
            // Cambiar estado a EN_ESPERA si aún no está descargando
            estadosAssets.putIfAbsent(nombreAsset, EstadoAsset.PENDIENTE);
            
            // Esperar mientras no haya plazas disponibles
            while (plazasOcupadas >= CAPACIDAD_MAXIMA) {
                System.out.println("[ESPERA] " + nombreAsset + " está esperando una plaza (ocupadas: " + plazasOcupadas + "/3)");
                estadosAssets.put(nombreAsset, EstadoAsset.EN_ESPERA);
                plazaDisponible.await();
            }
            
            // Adquirir la plaza
            plazasOcupadas++;
            int activas = operacionesActivas.incrementAndGet();
            
            // Actualizar máximo simultáneo
            int maxActual = maxSimultaneas.get();
            if (activas > maxActual) {
                maxSimultaneas.set(activas);
            }
            
            estadosAssets.put(nombreAsset, EstadoAsset.DESCARGANDO);
            System.out.println("[ADQUIERE] " + nombreAsset + " adquiere una plaza (activas: " + activas + "/3)");
        } finally {
            lock.unlock();
        }
    }

    /**
     * Libera una plaza reservada y notifica a las tareas en espera.
     * 
     * @param nombreAsset nombre del asset que libera la plaza
     */
    public void liberarPlaza(String nombreAsset) {
        lock.lock();
        try {
            if (plazasOcupadas > 0) {
                plazasOcupadas--;
                int activas = operacionesActivas.decrementAndGet();
                descargasCompletadas.incrementAndGet();
                
                estadosAssets.put(nombreAsset, EstadoAsset.DESCARGADO);
                System.out.println("[LIBERA]  " + nombreAsset + " libera su plaza (activas: " + activas + "/3)");
                
                // Avisar a todas las tareas esperando que se liberó una plaza
                plazaDisponible.signalAll();
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Obtiene el estado actual de un asset.
     */
    public EstadoAsset obtenerEstado(String nombreAsset) {
        return estadosAssets.getOrDefault(nombreAsset, EstadoAsset.PENDIENTE);
    }

    /**
     * Obtiene el número de descargas completadas.
     */
    public int obtenerDescargasCompletadas() {
        return descargasCompletadas.get();
    }

    /**
     * Obtiene el máximo de operaciones simultáneas observado.
     */
    public int obtenerMaxSimultaneas() {
        return maxSimultaneas.get();
    }

    /**
     * Obtiene el número actual de operaciones activas.
     */
    public int obtenerOperacionesActivas() {
        return operacionesActivas.get();
    }

    /**
     * Obtiene un mapa con los estados de todos los assets.
     */
    public ConcurrentHashMap<String, EstadoAsset> obtenerEstados() {
        return new ConcurrentHashMap<>(estadosAssets);
    }

    /**
     * Establece el estado de un asset (para manejo de interrupciones).
     */
    public void establecerEstado(String nombreAsset, EstadoAsset estado) {
        estadosAssets.put(nombreAsset, estado);
    }

    /**
     * Reinicia el gestor (para pruebas múltiples).
     */
    public void reiniciar() {
        lock.lock();
        try {
            plazasOcupadas = 0;
            descargasCompletadas.set(0);
            operacionesActivas.set(0);
            maxSimultaneas.set(0);
            estadosAssets.clear();
        } finally {
            lock.unlock();
        }
    }
}
