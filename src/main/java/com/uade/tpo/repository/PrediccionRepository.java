package com.uade.tpo.repository;

import com.uade.tpo.model.dto.analitica.PrediccionAtraso;

import java.util.List;

/** Persistencia de las predicciones de atraso en MongoDB (colección PrediccionesRiesgo). */
public interface PrediccionRepository {
    /** Guarda la predicción vigente de cada envío, reemplazando la anterior del mismo envío. */
    void guardar(List<PrediccionAtraso> predicciones);

    /** Predicciones guardadas, una por envío. */
    List<PrediccionAtraso> listar();
}
