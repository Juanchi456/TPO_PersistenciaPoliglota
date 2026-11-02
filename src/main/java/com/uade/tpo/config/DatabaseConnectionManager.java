package com.uade.tpo.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Session;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestor Singleton de conexiones y pools para la arquitectura poliglota:
 * - PostgreSQL (Relacional - Pool HikariCP)
 * - MongoDB (Documental - Pool MongoClient)
 * - Neo4j (Grafos - Pool Bolt Driver)
 */
public class DatabaseConnectionManager implements AutoCloseable {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConnectionManager.class);
    private static DatabaseConnectionManager instance;

    private HikariDataSource postgresDataSource;
    private MongoClient mongoClient;
    private Driver neo4jDriver;

    public record HealthCheckResult(
        boolean ok,
        String motor,
        String detalles,
        long latenciaMs,
        String error
    ) {}

    private DatabaseConnectionManager() {
        // Inicializacion perezosa de conexiones
    }

    public static synchronized DatabaseConnectionManager getInstance() {
        if (instance == null) {
            instance = new DatabaseConnectionManager();
        }
        return instance;
    }

    // --- 1. PostgreSQL (Relacional - Pool HikariCP) ---
    public synchronized HikariDataSource getPostgresDataSource() {
        if (postgresDataSource == null) {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(AppConfig.getPostgresUrl());
            config.setUsername(AppConfig.getPostgresUser());
            config.setPassword(AppConfig.getPostgresPassword());
            config.setMaximumPoolSize(5);
            config.setMinimumIdle(1);
            config.setIdleTimeout(30000);
            config.setConnectionTimeout(10000);
            config.setPoolName("PostgresPool");
            postgresDataSource = new HikariDataSource(config);
        }
        return postgresDataSource;
    }

    public Connection getPostgresConnection() throws java.sql.SQLException {
        return getPostgresDataSource().getConnection();
    }

    public HealthCheckResult testPostgres() {
        long start = System.currentTimeMillis();
        try (Connection conn = getPostgresConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT version();")) {
            long latency = System.currentTimeMillis() - start;
            DatabaseMetaData meta = conn.getMetaData();
            String version = rs.next() ? rs.getString(1) : meta.getDatabaseProductVersion();
            // Resumir versión
            String versionCorta = version.contains("\n") ? version.substring(0, version.indexOf("\n")) : version;
            return new HealthCheckResult(true, "PostgreSQL (Relacional)", "Version: " + versionCorta, latency, null);
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            logger.error("Error al conectar a PostgreSQL: {}", e.getMessage());
            return new HealthCheckResult(false, "PostgreSQL (Relacional)", null, latency, e.getMessage());
        }
    }

    // --- 2. MongoDB (Documental) ---
    public synchronized MongoClient getMongoClient() {
        if (mongoClient == null) {
            mongoClient = MongoClients.create(AppConfig.getMongoUri());
        }
        return mongoClient;
    }

    public MongoDatabase getMongoDatabase() {
        return getMongoClient().getDatabase(AppConfig.getMongoDatabase());
    }

    public HealthCheckResult testMongo() {
        long start = System.currentTimeMillis();
        try {
            MongoDatabase db = getMongoDatabase();
            Document pingResult = db.runCommand(new Document("ping", 1));
            long latency = System.currentTimeMillis() - start;
            boolean ok = pingResult.getDouble("ok") != null && pingResult.getDouble("ok") == 1.0;
            long countCollections = db.listCollectionNames().into(new java.util.ArrayList<>()).size();
            String detalles = "Colecciones existentes: " + countCollections + " en base '" + db.getName() + "'";
            return new HealthCheckResult(ok, "MongoDB (Documental)", detalles, latency, null);
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            logger.error("Error al conectar a MongoDB: {}", e.getMessage());
            return new HealthCheckResult(false, "MongoDB (Documental)", null, latency, e.getMessage());
        }
    }

    // --- 3. Neo4j (Grafos) ---
    public synchronized Driver getNeo4jDriver() {
        if (neo4jDriver == null) {
            neo4jDriver = GraphDatabase.driver(
                AppConfig.getNeo4jUri(),
                AuthTokens.basic(AppConfig.getNeo4jUser(), AppConfig.getNeo4jPassword())
            );
        }
        return neo4jDriver;
    }

    public HealthCheckResult testNeo4j() {
        long start = System.currentTimeMillis();
        try {
            Driver driver = getNeo4jDriver();
            driver.verifyConnectivity();
            try (Session session = driver.session()) {
                String neo4jVersion = session.run("CALL dbms.components() YIELD versions RETURN versions[0] AS version LIMIT 1")
                    .single()
                    .get("version")
                    .asString();
                long latency = System.currentTimeMillis() - start;
                return new HealthCheckResult(true, "Neo4j (Grafos)", "Version: Neo4j " + neo4jVersion + " (Bolt)", latency, null);
            }
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            logger.error("Error al conectar a Neo4j: {}", e.getMessage());
            return new HealthCheckResult(false, "Neo4j (Grafos)", null, latency, e.getMessage());
        }
    }

    // --- Verificacion unificada ---
    public Map<String, HealthCheckResult> verificarTodasLasConexiones() {
        Map<String, HealthCheckResult> resultados = new LinkedHashMap<>();
        resultados.put("PostgreSQL", testPostgres());
        resultados.put("MongoDB", testMongo());
        resultados.put("Neo4j", testNeo4j());
        return resultados;
    }

    @Override
    public synchronized void close() {
        if (postgresDataSource != null) {
            try {
                postgresDataSource.close();
                postgresDataSource = null;
                logger.info("Conexion con PostgreSQL (Pool HikariCP) cerrada correctamente.");
            } catch (Exception e) {
                logger.warn("Error al cerrar PostgreSQL HikariDataSource: {}", e.getMessage());
            }
        }
        if (mongoClient != null) {
            try {
                mongoClient.close();
                mongoClient = null;
                logger.info("Conexion con MongoDB cerrada correctamente.");
            } catch (Exception e) {
                logger.warn("Error al cerrar MongoClient: {}", e.getMessage());
            }
        }
        if (neo4jDriver != null) {
            try {
                neo4jDriver.close();
                neo4jDriver = null;
                logger.info("Conexion con Neo4j Driver cerrada correctamente.");
            } catch (Exception e) {
                logger.warn("Error al cerrar Neo4jDriver: {}", e.getMessage());
            }
        }
    }
}
