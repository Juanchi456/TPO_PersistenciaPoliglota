package com.uade.tpo.service;

import com.uade.tpo.model.relacional.ReglaMonitoreo;
import com.uade.tpo.model.relacional.TipoSensor;
import com.uade.tpo.repository.ReglaMonitoreoRepository;
import com.uade.tpo.repository.jdbc.JdbcReglaMonitoreoRepository;

import java.util.List;

public class AbmReglasMonitoreoService {
    private final ReglaMonitoreoRepository repository;

    public AbmReglasMonitoreoService() {
        this(new JdbcReglaMonitoreoRepository());
    }

    public AbmReglasMonitoreoService(ReglaMonitoreoRepository repository) {
        this.repository = repository;
    }

    public ReglaMonitoreo alta(ReglaMonitoreo regla) {
        validate(regla);
        if (repository.findById(regla.idRegla()).isPresent()) {
            throw new IllegalArgumentException("Ya existe la regla: " + regla.idRegla());
        }
        return repository.create(regla);
    }

    public ReglaMonitoreo modificar(ReglaMonitoreo regla) {
        validate(regla);
        if (repository.findById(regla.idRegla()).isEmpty()) {
            throw new IllegalArgumentException("Regla inexistente: " + regla.idRegla());
        }
        return repository.update(regla);
    }

    public List<ReglaMonitoreo> listar() {
        return repository.findAll();
    }

    public void baja(String id) {
        repository.delete(id);
    }

    private static void validate(ReglaMonitoreo r) {
        if (r == null || r.idRegla() == null || r.idRegla().isBlank()) {
            throw new IllegalArgumentException("El ID de la regla es obligatorio");
        }
        TipoSensor.fromValue(r.tipoSensor());
        if (r.variable() == null || r.variable().isBlank()) throw new IllegalArgumentException("La variable es obligatoria");
        if (!List.of(">", ">=", "<", "<=", "=").contains(r.operador())) {
            throw new IllegalArgumentException("Operador inválido");
        }
        if (r.valorUmbral() == null || r.unidad() == null || r.unidad().isBlank()) {
            throw new IllegalArgumentException("Umbral y unidad son obligatorios");
        }
        if (r.severidad() == null ||
                !List.of("BAJA", "MEDIA", "ALTA", "CRITICA").contains(r.severidad().toUpperCase())) {
            throw new IllegalArgumentException("Severidad inválida");
        }
        if (r.estado() == null || !List.of("ACTIVO", "INACTIVO").contains(r.estado().toUpperCase())) {
            throw new IllegalArgumentException("Estado de regla inválido");
        }
        if (r.fechaVigenciaDesde() == null ||
                (r.fechaVigenciaHasta() != null && r.fechaVigenciaHasta().isBefore(r.fechaVigenciaDesde()))) {
            throw new IllegalArgumentException("La vigencia de la regla no es válida");
        }
    }
}
