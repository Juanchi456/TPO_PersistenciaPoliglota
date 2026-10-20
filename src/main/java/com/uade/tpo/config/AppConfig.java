package com.uade.tpo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Gestor centralizado de configuración de la aplicación.
 * Carga los parámetros desde application.properties y permite sobreescritura
 * mediante variables de entorno del sistema.
 */
public class AppConfig {
    private static final Logger logger = LoggerFactory.getLogger(AppConfig.class);
    private static final Properties properties = new Properties();

    static {
        try (InputStream input = AppConfig.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                properties.load(input);
            } else {
                logger.warn("No se encontró application.properties en el classpath. Usando valores por defecto.");
            }
        } catch (IOException ex) {
            logger.error("Error al cargar application.properties", ex);
        }
    }

    public static String get(String key, String defaultValue) {
        String envKey = key.toUpperCase().replace('.', '_');
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal;
        }
        return properties.getProperty(key, defaultValue);
    }

    // PostgreSQL
    public static String getPostgresUrl() {
        return get("db.postgres.url", "jdbc:postgresql://localhost:5432/tpo_logistica");
    }

    public static String getPostgresUser() {
        return get("db.postgres.user", "postgres");
    }

    public static String getPostgresPassword() {
        return get("db.postgres.password", "secretpassword");
    }

    // MongoDB
    public static String getMongoUri() {
        return get("db.mongo.uri", "mongodb://root:secretpassword@localhost:27017/?authSource=admin");
    }

    public static String getMongoDatabase() {
        return get("db.mongo.database", "tpo_logistica");
    }

    // Neo4j
    public static String getNeo4jUri() {
        return get("db.neo4j.uri", "bolt://localhost:7687");
    }

    public static String getNeo4jUser() {
        return get("db.neo4j.user", "neo4j");
    }

    public static String getNeo4jPassword() {
        return get("db.neo4j.password", "secretpassword");
    }
}
