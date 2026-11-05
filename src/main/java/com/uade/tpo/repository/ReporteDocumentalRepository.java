package com.uade.tpo.repository;

import com.uade.tpo.model.dto.analitica.ReporteGenerado;

import java.util.Optional;

/** Reportes generados en MongoDB (colección Reportes). */
public interface ReporteDocumentalRepository {
    void guardar(ReporteGenerado reporte);

    /** Busca por ID de reporte o por ID de solicitud. */
    Optional<ReporteGenerado> buscar(String idReporteOSolicitud);
}
