package com.uade.tpo.repository;

import com.uade.tpo.model.dto.mensajeria.MensajeChat;
import com.uade.tpo.model.dto.mensajeria.ResumenConversacion;
import com.uade.tpo.model.dto.mensajeria.TipoParte;

import java.util.List;

/** Mensajes de la colección Mensajes de MongoDB. */
public interface MensajeRepository {
    void guardar(MensajeChat mensaje);

    /**
     * Guarda en una sola inserción los mensajes de un envío masivo; cada uno queda en la
     * conversación de su destinatario y marcado con el mismo idDifusion.
     */
    void guardarDifusion(String idDifusion, List<MensajeChat> mensajes);

    /** Conversación completa con una parte, en orden cronológico. */
    List<MensajeChat> conversacion(TipoParte tipo, int idParte);

    /**
     * Una fila por conversación con la cantidad de mensajes y el último mensaje.
     * El nombre de la parte queda nulo: lo completa el servicio desde PostgreSQL.
     */
    List<ResumenConversacion> resumenes();
}
