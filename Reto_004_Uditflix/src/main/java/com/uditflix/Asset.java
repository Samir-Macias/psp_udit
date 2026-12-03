package com.uditflix;

/**
 * Representa un asset gráfico a descargar.
 * Contiene el nombre del archivo y la duración simulada de la descarga.
 */
public class Asset {
    private final String nombre;
    private final long duracionMs;

    public Asset(String nombre, long duracionMs) {
        this.nombre = nombre;
        this.duracionMs = duracionMs;
    }

    public String getNombre() {
        return nombre;
    }

    public long getDuracionMs() {
        return duracionMs;
    }

    @Override
    public String toString() {
        return nombre + " (" + duracionMs + "ms)";
    }
}
