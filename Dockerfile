# Etapa 1: Compilación con Maven y JDK 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Descarga de dependencias en capa cacheable
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Compilación y empaquetado del fat JAR
COPY src ./src
RUN mvn clean package -DskipTests

# Etapa 2: Imagen ligera de ejecución con JRE 21
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

COPY --from=build /app/target/tpo-persistencia-poliglota-1.0-SNAPSHOT.jar app.jar

# Variables de entorno por defecto apuntando a los nombres de servicio de Docker Compose
ENV POSTGRES_URL="jdbc:postgresql://postgres:5432/tpo_logistica"
ENV POSTGRES_USER="postgres"
ENV POSTGRES_PASSWORD="secretpassword"
ENV MONGO_URI="mongodb://root:secretpassword@mongodb:27017/?authSource=admin"
ENV NEO4J_URI="bolt://neo4j:7687"
ENV NEO4J_USER="neo4j"
ENV NEO4J_PASSWORD="secretpassword"

ENTRYPOINT ["java", "-jar", "app.jar"]
