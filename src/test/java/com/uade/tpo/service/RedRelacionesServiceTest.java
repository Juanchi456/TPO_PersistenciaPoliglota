package com.uade.tpo.service;

import com.uade.tpo.model.dto.analitica.ClientesConectados;
import com.uade.tpo.model.dto.analitica.RelacionClienteTercero;
import com.uade.tpo.model.dto.analitica.RolTercero;
import com.uade.tpo.model.dto.analitica.VinculoRed;
import com.uade.tpo.repository.RedRelacionesRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RedRelacionesServiceTest {
    private final FakeRed repository = new FakeRed();
    private final RedRelacionesService service = new RedRelacionesService(repository);

    @Test
    void tercerosDeClienteListanOperadoresAntesQueProveedoresYPorCantidadDeEnvios() {
        repository.vinculos = List.of(
                vinculo(9103, RolTercero.PROVEEDOR, 5),
                vinculo(9104, RolTercero.OPERADOR_LOGISTICO, 2),
                vinculo(9102, RolTercero.OPERADOR_LOGISTICO, 4));

        List<VinculoRed> terceros = service.tercerosDeCliente(9001, false);

        assertEquals(List.of(9102, 9104, 9103), terceros.stream().map(VinculoRed::id).toList());
        assertFalse(repository.ultimoIncluirCancelados);
    }

    @Test
    void mapaAgrupaPorClienteConservandoOrdenDeRolesYEnvios() {
        repository.relaciones = List.of(
                relacion(2, 9101, RolTercero.PROVEEDOR, 1),
                relacion(1, 9103, RolTercero.PROVEEDOR, 3),
                relacion(1, 9102, RolTercero.OPERADOR_LOGISTICO, 1),
                relacion(1, 9104, RolTercero.OPERADOR_LOGISTICO, 2));

        Map<String, List<RelacionClienteTercero>> mapa = service.mapaPorCliente(true);

        assertEquals(List.of("1 - Cliente 1", "2 - Cliente 2"), List.copyOf(mapa.keySet()));
        assertEquals(List.of(9104, 9102, 9103),
                mapa.get("1 - Cliente 1").stream().map(RelacionClienteTercero::idTercero).toList());
        assertTrue(repository.ultimoIncluirCancelados);
    }

    @Test
    void clientesConectadosUsaOperadoresPorDefectoYOrdenaPorTercerosEnComun() {
        repository.conectados = List.of(
                new ClientesConectados(1, "A", 3, "C", List.of("9102 - Op 1")),
                new ClientesConectados(1, "A", 2, "B", List.of("9102 - Op 1", "9104 - Op 2")));

        List<ClientesConectados> pares = service.clientesConectados(null, false);

        assertEquals(RolTercero.OPERADOR_LOGISTICO, repository.ultimoRol);
        assertEquals(2, pares.get(0).idClienteB());
        assertEquals(2, pares.get(0).tercerosEnComun().size());
    }

    @Test
    void rolSeResuelveDesdeLaRelacionDeNeo4j() {
        assertEquals(RolTercero.OPERADOR_LOGISTICO, RolTercero.desdeRelacion("REALIZADO_POR"));
        assertEquals(RolTercero.PROVEEDOR, RolTercero.desdeRelacion("PROVISTO_POR"));
        assertThrows(IllegalArgumentException.class, () -> RolTercero.desdeRelacion("USA"));
    }

    private static VinculoRed vinculo(int id, RolTercero rol, long envios) {
        return new VinculoRed(id, "Tercero " + id, rol, envios, envios, List.of());
    }

    private static RelacionClienteTercero relacion(int cliente, int tercero, RolTercero rol, long envios) {
        return new RelacionClienteTercero(cliente, "Cliente " + cliente, tercero, "Tercero " + tercero, rol, envios, envios);
    }

    private static final class FakeRed implements RedRelacionesRepository {
        private List<VinculoRed> vinculos = List.of();
        private List<RelacionClienteTercero> relaciones = List.of();
        private List<ClientesConectados> conectados = List.of();
        private boolean ultimoIncluirCancelados;
        private RolTercero ultimoRol;

        @Override
        public List<VinculoRed> tercerosDeCliente(int idCliente, boolean incluirCancelados) {
            ultimoIncluirCancelados = incluirCancelados;
            return vinculos;
        }

        @Override
        public List<VinculoRed> clientesDeTercero(int idTercero, boolean incluirCancelados) {
            ultimoIncluirCancelados = incluirCancelados;
            return vinculos;
        }

        @Override
        public List<RelacionClienteTercero> relaciones(boolean incluirCancelados) {
            ultimoIncluirCancelados = incluirCancelados;
            return relaciones;
        }

        @Override
        public List<ClientesConectados> clientesConectados(RolTercero rol, boolean incluirCancelados) {
            ultimoRol = rol;
            ultimoIncluirCancelados = incluirCancelados;
            return conectados;
        }
    }
}
