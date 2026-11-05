package com.uade.tpo.repository;

import com.uade.tpo.model.dto.analitica.ClientesConectados;
import com.uade.tpo.model.dto.analitica.RelacionClienteTercero;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.VinculoRed;

import java.util.List;

/**
 * Consultas de la red Cliente -SOLICITA-> Envio -TIENE_TRAMO-> Tramo
 * -REALIZADO_POR|PROVISTO_POR-> Tercero proyectada en Neo4j.
 */
public interface RedRelacionesRepository {
    /** Operadores y proveedores con los que trabaja un cliente. */
    List<VinculoRed> tercerosDeCliente(int idCliente, boolean incluirCancelados);

    /** Clientes atendidos por un tercero, en cualquiera de sus roles. */
    List<VinculoRed> clientesDeTercero(int idTercero, boolean incluirCancelados);

    /** Todas las aristas agregadas cliente -> tercero. */
    List<RelacionClienteTercero> relaciones(boolean incluirCancelados);

    /** Pares de clientes que comparten al menos un tercero con el rol indicado. */
    List<ClientesConectados> clientesConectados(RolTercero rol, boolean incluirCancelados);
}
