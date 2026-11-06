package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.dto.analitica.ClientesConectados;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.VinculoRed;
import com.uade.tpo.service.RedRelacionesService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.neo4j.driver.Session;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Valida la red de relaciones contra scripts/seed-analitica-neo4j.cypher.
 * Se omite si la proyección de los envíos históricos no está cargada.
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class RedRelacionesIntegrationTest {
    private static RedRelacionesService red;

    @BeforeAll
    static void setUp() {
        try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
            long envios = session.run("MATCH (e:Envio) WHERE e.id_envio >= 'ENV-2026-0001' AND e.id_envio <= 'ENV-2026-0061' RETURN count(e)")
                    .single().get(0).asLong();
            assumeTrue(envios >= 61, "Ejecutar scripts/seed-analitica.ps1 antes de esta prueba");
        }
        red = new RedRelacionesService();
    }

    @AfterAll
    static void tearDown() {
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void cliente9004TrabajaConElOperador9106YElProveedor9101() {
        List<VinculoRed> terceros = red.tercerosDeCliente(9004, false);
        VinculoRed operador = buscar(terceros, 9106, RolTercero.OPERADOR_LOGISTICO);
        assertTrue(operador.envios() >= 5);
        assertTrue(operador.idsEnvio().contains("ENV-2026-0003"));
        assertNotNull(buscar(terceros, 9101, RolTercero.PROVEEDOR));
        assertEquals(RolTercero.OPERADOR_LOGISTICO, terceros.get(0).rol(), "operadores primero");
    }

    @Test
    void filtroDeCanceladosAfectaALosClientesDeLaAerolinea() {
        VinculoRed sinCancelados = buscar(red.clientesDeTercero(9105, false), 9003, RolTercero.PROVEEDOR);
        VinculoRed conCancelados = buscar(red.clientesDeTercero(9105, true), 9003, RolTercero.PROVEEDOR);
        assertFalse(sinCancelados.idsEnvio().contains("ENV-2026-0026"));
        assertTrue(conCancelados.idsEnvio().contains("ENV-2026-0026"));
        assertEquals(sinCancelados.envios() + 1, conCancelados.envios());
    }

    @Test
    void clientes9002y9004QuedanConectadosPorOperadoresEnComun() {
        ClientesConectados par = red.clientesConectados(RolTercero.OPERADOR_LOGISTICO, false).stream()
                .filter(c -> c.idClienteA() == 9002 && c.idClienteB() == 9004)
                .findFirst().orElseThrow();
        assertTrue(par.tercerosEnComun().stream().anyMatch(t -> t.startsWith("9102 - ")));
        assertTrue(par.tercerosEnComun().stream().anyMatch(t -> t.startsWith("9104 - ")));
    }

    @Test
    void mapaIncluyeATodosLosClientesHistoricos() {
        var mapa = red.mapaPorCliente(false);
        for (int cliente = 9001; cliente <= 9014; cliente++) {
            String prefijo = cliente + " - ";
            assertTrue(mapa.keySet().stream().anyMatch(k -> k.startsWith(prefijo)), "falta el cliente " + cliente);
        }
    }

    private static VinculoRed buscar(List<VinculoRed> vinculos, int id, RolTercero rol) {
        return vinculos.stream().filter(v -> v.id() == id && v.rol() == rol).findFirst().orElseThrow();
    }
}
