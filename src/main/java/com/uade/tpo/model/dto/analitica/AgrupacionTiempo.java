package com.uade.tpo.model.dto.analitica;

/**
 * Agrupaciones permitidas para el reporte de tiempos promedio de entrega.
 * La expresión SQL es fija por valor, por lo que nunca proviene del usuario.
 */
public enum AgrupacionTiempo {
    GLOBAL("Todos los envíos", "'Todos los envíos'"),
    RUTA("Ruta", "e.origen || ' (' || e.origen_pais || ') -> ' || e.destino || ' (' || e.destino_pais || ')'"),
    PAIS_DESTINO("País de destino", "e.destino_pais"),
    PRIORIDAD("Prioridad", "e.prioridad");

    private final String etiqueta;
    private final String expresionSql;

    AgrupacionTiempo(String etiqueta, String expresionSql) {
        this.etiqueta = etiqueta;
        this.expresionSql = expresionSql;
    }

    public String etiqueta() {
        return etiqueta;
    }

    public String expresionSql() {
        return expresionSql;
    }
}
