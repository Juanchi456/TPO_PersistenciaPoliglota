package com.uade.tpo.repository;

import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;

public interface Neo4jPartyProjectionRepository {
    void upsertCliente(Cliente cliente);
    void upsertTercero(Tercero tercero);
    void deleteCliente(Integer idCliente);
    void deleteTercero(Integer idTercero);
}
