package com.uade.tpo.model.dto.mensajeria;

import java.time.LocalDateTime;

/** Una conversación agregada desde MongoDB y enriquecida con el nombre de la parte (PostgreSQL). */
public record ResumenConversacion(
        TipoParte tipoParte,
        int idParte,
        String nombre,
        long mensajes,
        LocalDateTime ultimoMensaje,
        Direccion ultimaDireccion,
        String ultimoTexto
) {
}
