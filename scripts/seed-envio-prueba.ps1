$ErrorActionPreference = "Stop"

# Carga los envíos de prueba ENV-2026-0062 a 0067 en PostgreSQL y luego su
# proyección en Neo4j. Las credenciales se toman de las variables de entorno de
# cada contenedor. docker cp conserva los bytes UTF-8 (canalizar Get-Content
# hacia docker exec corrompe acentos y eñes en Windows PowerShell 5.1).

function Assert-LastExit([string] $mensaje) {
    if ($LASTEXITCODE -ne 0) {
        throw $mensaje
    }
}

Write-Host "PostgreSQL: cargando envios de prueba..." -ForegroundColor Yellow
docker cp "$PSScriptRoot\seed-envio-prueba.sql" postgres_relacional:/tmp/seed-envio-prueba.sql
Assert-LastExit "No se pudo copiar el script de PostgreSQL."
docker exec postgres_relacional psql -q -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica -f /tmp/seed-envio-prueba.sql
Assert-LastExit "La carga de envios de prueba en PostgreSQL fallo."

Write-Host "Neo4j: proyectando envios de prueba..." -ForegroundColor Yellow
docker cp "$PSScriptRoot\seed-envio-prueba-neo4j.cypher" neo4j_nosql:/tmp/seed-envio-prueba-neo4j.cypher
Assert-LastExit "No se pudo copiar el script de Neo4j."
docker exec neo4j_nosql sh -c 'cypher-shell -u "${NEO4J_AUTH%%/*}" -p "${NEO4J_AUTH#*/}" -f /tmp/seed-envio-prueba-neo4j.cypher > /dev/null'
Assert-LastExit "La proyeccion de envios de prueba en Neo4j fallo."

Write-Host "MongoDB: cargando lecturas e incidente de los envios de prueba..." -ForegroundColor Yellow
docker cp "$PSScriptRoot\seed-envio-prueba-mongodb.js" mongodb_nosql:/tmp/seed-envio-prueba-mongodb.js
Assert-LastExit "No se pudo copiar el script de MongoDB."
docker exec mongodb_nosql sh -c 'mongosh --quiet -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --file /tmp/seed-envio-prueba-mongodb.js'
Assert-LastExit "La carga de lecturas de prueba en MongoDB fallo."

Write-Host "PostgreSQL: registrando la ultima lectura de cada sensor..." -ForegroundColor Yellow
& "$PSScriptRoot\sincronizar-ultima-lectura.ps1"

Write-Host "Envios de prueba cargados correctamente." -ForegroundColor Green
