package es.udit.chat;

/**
 * Un mensaje del chat. Es un record: solo guarda datos y no se modifica.
 * El servidor asigna id y enviadoEn (no el cliente), como dice el diseño,
 * para que el orden no dependa del reloj de cada móvil.
 * En la demo no hay login: emisorId es el nombre con el que se unió el usuario.
 */
public record Mensaje(
        String id,
        String conversacionId,
        String emisorId,
        String texto,
        String enviadoEn) {
}
