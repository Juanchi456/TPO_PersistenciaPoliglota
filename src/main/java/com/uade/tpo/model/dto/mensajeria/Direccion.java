package com.uade.tpo.model.dto.mensajeria;

/** Sentido del mensaje visto desde la empresa. */
public enum Direccion {
    /** La empresa le escribe a la parte. */
    ENVIADO,
    /** Mensaje de la parte hacia la empresa (solo existen en los datos de demostración). */
    RECIBIDO
}
