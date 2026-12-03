package com.uditflix;

/**
 * Estados posibles de un asset durante su ciclo de vida de descarga.
 */
public enum EstadoAsset {
    PENDIENTE("Pendiente"),
    EN_ESPERA("En espera"),
    DESCARGANDO("Descargando"),
    DESCARGADO("Descargado"),
    INTERRUMPIDO("Interrumpido");

    private final String descripcion;

    EstadoAsset(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
