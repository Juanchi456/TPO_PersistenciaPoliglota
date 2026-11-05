package com.uade.tpo.model.dto.analitica;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Parámetros de un reporte facturable. El cliente es a la vez el filtro y quien paga. */
public record ParametrosReporte(int idCliente, PeriodoConsulta periodo, String paisDestino) {
    public ParametrosReporte {
        periodo = periodo == null ? PeriodoConsulta.completo() : periodo;
        paisDestino = paisDestino == null || paisDestino.isBlank() ? null : paisDestino.trim();
    }

    /** Representación clave-valor para JSONB (PostgreSQL) y el documento del reporte (MongoDB). */
    public Map<String, String> comoMapa() {
        Map<String, String> mapa = new LinkedHashMap<>();
        mapa.put("id_cliente", String.valueOf(idCliente));
        mapa.put("desde", Objects.toString(periodo.desde(), ""));
        mapa.put("hasta", Objects.toString(periodo.hasta(), ""));
        mapa.put("pais_destino", Objects.toString(paisDestino, ""));
        return mapa;
    }
}
