package com.uade.tpo.repository.neo4j;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.repository.Neo4jPartyProjectionRepository;
import com.uade.tpo.repository.RepositoryException;
import org.neo4j.driver.Session;
import java.util.HashMap;
import java.util.Map;

public class Neo4jPartyProjectionRepositoryImpl implements Neo4jPartyProjectionRepository {
    private final DatabaseConnectionManager connections;

    public Neo4jPartyProjectionRepositoryImpl() {
        this(DatabaseConnectionManager.getInstance());
    }

    public Neo4jPartyProjectionRepositoryImpl(DatabaseConnectionManager connections) {
        this.connections = connections;
    }

    @Override
    public void upsertCliente(Cliente cliente) {
        run("""
                MERGE (c:Cliente {id_cliente: $id})
                SET c.razon_social=$razonSocial, c.cuit=$cuit, c.email=$email,
                    c.telefono=$telefono, c.direccion=$direccion, c.pais=$pais, c.estado=$estado
                """, params("id", cliente.getIdCliente(), "razonSocial", cliente.getRazonSocial(), "cuit", cliente.getCuit(),
                "email", cliente.getEmail(), "telefono", cliente.getTelefono(), "direccion", cliente.getDireccion(),
                "pais", cliente.getPais(), "estado", cliente.getEstado()));
    }

    @Override
    public void upsertTercero(Tercero tercero) {
        run("""
                MERGE (t:Tercero {id_tercero: $id})
                SET t.tipo_persona=$tipoPersona, t.razon_social=$razonSocial, t.cuit=$cuit,
                    t.email=$email, t.telefono=$telefono, t.direccion=$direccion,
                    t.pais=$pais, t.estado=$estado, t.rol=$rol
                """, params(
                "id", tercero.idTercero(), "tipoPersona", tercero.tipoPersona(), "razonSocial", tercero.razonSocial(),
                "cuit", tercero.cuit(), "email", tercero.email(), "telefono", tercero.telefono(),
                "direccion", tercero.direccion(), "pais", tercero.pais(), "estado", tercero.estado(), "rol", "TERCERO"));
    }

    @Override
    public void deleteCliente(Integer idCliente) {
        run("MATCH (c:Cliente {id_cliente: $id}) SET c.estado='INACTIVO'", params("id", idCliente));
    }

    @Override
    public void deleteTercero(Integer idTercero) {
        run("MATCH (t:Tercero {id_tercero: $id}) SET t.estado='INACTIVO'", params("id", idTercero));
    }

    private void run(String cypher, Map<String, Object> params) {
        try (Session session = connections.getNeo4jDriver().session()) {
            session.run(cypher, params).consume();
        } catch (RuntimeException e) {
            throw new RepositoryException("No se pudo actualizar la proyección en Neo4j", e);
        }
    }

    private static Map<String, Object> params(Object... values) {
        Map<String, Object> result = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            result.put((String) values[i], values[i + 1]);
        }
        return result;
    }

}
