package com.uade.tpo.repository;

import com.uade.tpo.model.dto.analitica.AgrupacionTiempo;
import com.uade.tpo.model.dto.analitica.CostoTransporte;
import com.uade.tpo.model.dto.analitica.EnvioResumen;
import com.uade.tpo.model.dto.analitica.FiltroEnvios;
import com.uade.tpo.model.dto.analitica.GastoMensualCliente;
import com.uade.tpo.model.dto.analitica.HistorialAtraso;
import com.uade.tpo.model.dto.analitica.PeriodoConsulta;
import com.uade.tpo.model.dto.analitica.RankingClienteVolumen;
import com.uade.tpo.model.dto.analitica.TiempoEnvioCliente;
import com.uade.tpo.model.dto.analitica.TiempoPromedioEntrega;
import com.uade.tpo.model.dto.analitica.TramoCompletado;
import com.uade.tpo.model.dto.analitica.TramoEnvio;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Consultas agregadas sobre PostgreSQL para analítica y reportes.
 * Devuelve datos sin ordenar ni enriquecer: el orden de los rankings y los
 * porcentajes se resuelven en los servicios.
 */
public interface AnaliticaRepository {
    /** Totales por cliente de envíos no cancelados creados en el período (posición = 0). */
    List<RankingClienteVolumen> volumenPorCliente(PeriodoConsulta periodo);

    /** Mínimo, máximo y promedio de días despacho-entrega por cliente, para entregas reales en el período. */
    List<TiempoEnvioCliente> tiemposPorCliente(PeriodoConsulta periodo);

    /** Tiempo promedio y demora promedio de envíos entregados en el período, según la agrupación. */
    List<TiempoPromedioEntrega> tiemposPromedioEntrega(PeriodoConsulta periodo, AgrupacionTiempo agrupacion);

    /** Costos de tramos por medio de transporte para envíos no cancelados creados en el período (porcentaje nulo). */
    List<CostoTransporte> costosPorMedioTransporte(PeriodoConsulta periodo);

    /** Facturación emitida por cliente y mes en el período; idCliente nulo = todos los clientes. */
    List<GastoMensualCliente> gastoMensualPorCliente(PeriodoConsulta periodo, Integer idCliente);

    /**
     * Envíos que cumplen los filtros de período (fecha de creación), país de
     * destino, estado y cliente. Los filtros de demora e incidentes se aplican
     * en el servicio, después de consultar MongoDB.
     */
    List<EnvioResumen> envios(FiltroEnvios filtro);

    /** Envíos con los IDs indicados (los inexistentes se omiten). */
    List<EnvioResumen> enviosPorId(Collection<String> idsEnvio);

    /** Tipo de contenedor (REFRIGERADO, SECO, ...) por ID de contenedor. */
    Map<String, String> tiposDeContenedor(Collection<String> idsContenedor);

    /** Tramos con salida y llegada reales cuya llegada real cae en el período. */
    List<TramoCompletado> tramosCompletados(PeriodoConsulta periodo);

    /** Envíos entregados (con fechas real y planificada) y atrasados, por país de destino y cliente. */
    List<HistorialAtraso> historialAtrasos();

    /** Todos los tramos de un envío ordenados por número de orden (vacía si no tiene tramos). */
    List<TramoEnvio> tramosDeEnvio(String idEnvio);

    /** Tramos (con países y fechas) de los envíos no cancelados creados en el período. */
    default List<com.uade.tpo.model.dto.analitica.TramoRuta> tramosConRuta(PeriodoConsulta periodo) {
        throw new UnsupportedOperationException("tramosConRuta");
    }
}
