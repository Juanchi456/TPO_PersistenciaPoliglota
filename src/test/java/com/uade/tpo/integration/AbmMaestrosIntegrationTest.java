package com.uade.tpo.integration;

import com.uade.tpo.config.DatabaseConnectionManager;
import com.uade.tpo.model.relacional.Cliente;
import com.uade.tpo.model.relacional.Tercero;
import com.uade.tpo.model.relacional.Usuario;
import com.uade.tpo.model.relacional.RolUsuario;
import com.uade.tpo.service.AbmMaestrosService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.neo4j.driver.Session;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas contra los contenedores reales. Ejecutar con:
 * mvnw.cmd -DrunIntegrationTests=true test
 */
@EnabledIfSystemProperty(named = "runIntegrationTests", matches = "true")
class AbmMaestrosIntegrationTest {
    private static final String RUN_ID = UUID.randomUUID().toString().substring(0, 8);
    private static final String CLIENT_CUIT = "20-IT-" + RUN_ID;
    private static final String SUPPLIER_CUIT = "30-IT-" + RUN_ID;
    private static final String OPERATOR_CUIT = "33-IT-" + RUN_ID;
    private static AbmMaestrosService service;

    @BeforeAll
    static void setUp() {
        service = AbmMaestrosService.fromDatabase();
        cleanupPostgres();
        cleanupNeo4j();
    }

    @AfterAll
    static void tearDown() {
        cleanupPostgres();
        cleanupNeo4j();
        DatabaseConnectionManager.getInstance().close();
    }

    @Test
    void clienteCompletaCicloAbmYSeProyectaEnNeo4j() {
        Cliente created = service.altaCliente(cliente(CLIENT_CUIT, "Cliente integración"));
        assertNotNull(created.getIdCliente());
        assertEquals("Cliente integración", service.listarClientes().stream()
                .filter(item -> created.getIdCliente().equals(item.getIdCliente()))
                .findFirst().orElseThrow().getRazonSocial());
        assertNeo4jNode("Cliente", "id_cliente", created.getIdCliente(), "Cliente integración", "ACTIVO");

        created.setRazonSocial("Cliente modificado");
        service.modificarCliente(created);
        assertNeo4jNode("Cliente", "id_cliente", created.getIdCliente(), "Cliente modificado", "ACTIVO");

        service.bajaCliente(created.getIdCliente());
        assertEquals("INACTIVO", service.listarClientes().stream()
                .filter(item -> created.getIdCliente().equals(item.getIdCliente()))
                .findFirst().orElseThrow().getEstado());
        assertNeo4jState("Cliente", "id_cliente", created.getIdCliente(), "INACTIVO");
    }

    @Test
    void proveedorCompletaCicloAbmYSeProyectaEnNeo4j() {
        Tercero created = service.altaProveedor(tercero(SUPPLIER_CUIT, "Proveedor integración"));
        assertNotNull(created.idTercero());
        assertEquals("Proveedor integración", service.listarProveedores().stream()
                .filter(item -> created.idTercero().equals(item.idTercero()))
                .findFirst().orElseThrow().razonSocial());
        assertNeo4jNode("Tercero", "id_tercero", created.idTercero(), "Proveedor integración", "ACTIVO");

        service.modificarProveedor(tercero(created.idTercero(), SUPPLIER_CUIT, "Proveedor modificado"));
        assertNeo4jNode("Tercero", "id_tercero", created.idTercero(), "Proveedor modificado", "ACTIVO");

        service.bajaProveedor(created.idTercero());
        assertNeo4jState("Tercero", "id_tercero", created.idTercero(), "INACTIVO");
    }

    @Test
    void operadorCompletaCicloAbmYSeProyectaEnNeo4j() {
        Tercero created = service.altaOperador(tercero(OPERATOR_CUIT, "Operador integración"));
        assertNotNull(created.idTercero());
        assertEquals(1, service.listarOperadores().stream()
                .filter(item -> created.idTercero().equals(item.idTercero())).count());

        service.modificarOperador(tercero(created.idTercero(), OPERATOR_CUIT, "Operador modificado"));
        assertNeo4jNode("Tercero", "id_tercero", created.idTercero(), "Operador modificado", "ACTIVO");

        service.bajaOperador(created.idTercero());
        assertNeo4jState("Tercero", "id_tercero", created.idTercero(), "INACTIVO");
    }

    @Test
    void usuarioCompletaCicloAbmEnPostgreSQLSinProyectarseEnNeo4j() {
        Usuario created = service.altaUsuario(new Usuario(
                null,                 null, RolUsuario.EMPLEADO.id(), "Usuario", "Integración",
                "usuario-" + RUN_ID + "@mail.com", "clave-secreta",
                LocalDateTime.now(), "ACTIVO"));
        assertNotNull(created.getIdUsuario());
        assertEquals(64, postgresString("SELECT contrasena_encriptada FROM usuario WHERE id_usuario = ?",
                created.getIdUsuario()).length());
        assertNotEquals("clave-secreta", postgresString(
                "SELECT contrasena_encriptada FROM usuario WHERE id_usuario = ?", created.getIdUsuario()));

        created.setNombre("Usuario modificado");
        service.modificarUsuario(created);
        assertEquals("Usuario modificado", postgresString(
                "SELECT nombre FROM usuario WHERE id_usuario = ?", created.getIdUsuario()));

        service.bajaUsuario(created.getIdUsuario());
        assertEquals("INACTIVO", postgresString(
                "SELECT estado FROM usuario WHERE id_usuario = ?", created.getIdUsuario()));
        assertNeo4jCount("MATCH (n) WHERE n.email = $email RETURN count(n)", "email",
                "usuario-" + RUN_ID + "@mail.com", 0);
    }

    private static Cliente cliente(String cuit, String name) {
        return new Cliente(null, name, cuit, "cliente-" + RUN_ID + "@mail.com",
                "1122334455", "Direccion de integración", "Argentina", "ACTIVO");
    }

    private static Tercero tercero(String cuit, String name) {
        return tercero(null, cuit, name);
    }

    private static Tercero tercero(Integer id, String cuit, String name) {
        return new Tercero(id, "JURIDICA", name, cuit,
                name.toLowerCase().replace(" ", "-") + "-" + RUN_ID + "@mail.com",
                "1122334455", "Direccion de integración", "Argentina", "ACTIVO");
    }

    private static void assertNeo4jNode(String label, String key, int id, String name, String state) {
        try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
            var record = session.run("MATCH (n:" + label + ") WHERE n." + key + " = $id RETURN n.razon_social AS name, n.estado AS state",
                    java.util.Map.of("id", id)).single();
            assertEquals(name, record.get("name").asString());
            assertEquals(state, record.get("state").asString());
        }
    }

    private static void assertNeo4jState(String label, String key, int id, String state) {
        try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
            var record = session.run("MATCH (n:" + label + ") WHERE n." + key + " = $id RETURN n.estado AS state",
                    java.util.Map.of("id", id)).single();
            assertEquals(state, record.get("state").asString());
        }
    }

    private static void assertNeo4jCount(String cypher, String key, String value, long expected) {
        try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
            long actual = session.run(cypher, java.util.Map.of(key, value)).single().get(0).asLong();
            assertEquals(expected, actual);
        }
    }

    private static String postgresString(String sql, int id) {
        try (Connection connection = DatabaseConnectionManager.getInstance().getPostgresConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                return result.getString(1);
            }
        } catch (Exception e) {
            throw new AssertionError("No se pudo consultar PostgreSQL", e);
        }
    }

    private static void cleanupPostgres() {
        try (Connection connection = DatabaseConnectionManager.getInstance().getPostgresConnection()) {
            delete(connection, "DELETE FROM usuario WHERE email = ?", "usuario-" + RUN_ID + "@mail.com");
            delete(connection, "DELETE FROM tercero_rol WHERE id_tercero IN (SELECT id_tercero FROM tercero WHERE cuit IN (?, ?, ?))",
                    CLIENT_CUIT, SUPPLIER_CUIT, OPERATOR_CUIT);
            delete(connection, "DELETE FROM cliente WHERE cuit = ?", CLIENT_CUIT);
            delete(connection, "DELETE FROM tercero WHERE cuit IN (?, ?, ?)", CLIENT_CUIT, SUPPLIER_CUIT, OPERATOR_CUIT);
        } catch (Exception e) {
            throw new AssertionError("No se pudo limpiar PostgreSQL", e);
        }
    }

    private static void delete(Connection connection, String sql, String... values) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setString(i + 1, values[i]);
            statement.executeUpdate();
        }
    }

    private static void cleanupNeo4j() {
        try (Session session = DatabaseConnectionManager.getInstance().getNeo4jDriver().session()) {
            session.run("MATCH (n) WHERE n.cuit IN [$client, $supplier, $operator] DETACH DELETE n",
                    java.util.Map.of("client", CLIENT_CUIT, "supplier", SUPPLIER_CUIT, "operator", OPERATOR_CUIT)).consume();
        }
    }
}
