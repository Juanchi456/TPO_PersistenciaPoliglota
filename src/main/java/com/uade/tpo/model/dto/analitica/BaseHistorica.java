package com.uade.tpo.model.dto.analitica;

/** Historial usado para el componente histórico de la predicción. */
public enum BaseHistorica {
    /** Envíos entregados del mismo cliente al mismo país (al menos 2). */
    CLIENTE_PAIS,
    /** Pocos casos del cliente: se usan todos los envíos entregados al país. */
    PAIS,
    /** Sin envíos entregados al país: componente histórico 0. */
    SIN_HISTORIAL,
    /** El envío ya está demorado: probabilidad 1. */
    YA_DEMORADO
}
