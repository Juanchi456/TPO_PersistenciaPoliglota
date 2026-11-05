package com.uade.tpo.model.dto.mensajeria;

import java.time.LocalDateTime;

/**
 * Mensaje de la colección Mensajes de MongoDB. La conversación se identifica por
 * (tipoParte, idParte); el nombre de la parte no se duplica: se lee de PostgreSQL.
 * Fecha en UTC.
 */
public record MensajeChat(
        String idMensaje,
        TipoParte tipoParte,
        int idParte,
        Direccion direccion,
        String texto,
        LocalDateTime fecha
) {
}
