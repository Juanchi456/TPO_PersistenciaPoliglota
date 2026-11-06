$ErrorActionPreference = "Stop"

# Carga los envíos históricos ENV-2026-0001 a 0061 en los tres motores, uno tras otro:
# PostgreSQL (fuente de verdad), Neo4j (proyección) y MongoDB (telemetría e incidentes).
# Las credenciales se toman de las variables de entorno de cada contenedor.

function Assert-LastExit([string] $mensaje) {
    if ($LASTEXITCODE -ne 0) {
        throw $mensaje
    }
}

Write-Host "PostgreSQL: cargando envios historicos..." -ForegroundColor Yellow
# docker cp conserva los bytes UTF-8; canalizar Get-Content hacia docker exec
# los recodifica en Windows PowerShell 5.1 y corrompe acentos y eñes.
docker cp "$PSScriptRoot\seed-analitica.sql" postgres_relacional:/tmp/seed-analitica.sql
Assert-LastExit "No se pudo copiar el script de PostgreSQL."
docker exec postgres_relacional psql -q -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica -f /tmp/seed-analitica.sql
Assert-LastExit "La carga historica en PostgreSQL fallo."

Write-Host "Neo4j: proyectando envios historicos..." -ForegroundColor Yellow
docker cp "$PSScriptRoot\seed-analitica-neo4j.cypher" neo4j_nosql:/tmp/seed-analitica-neo4j.cypher
Assert-LastExit "No se pudo copiar el script de Neo4j."
docker exec neo4j_nosql sh -c 'cypher-shell -u "${NEO4J_AUTH%%/*}" -p "${NEO4J_AUTH#*/}" -f /tmp/seed-analitica-neo4j.cypher > /dev/null'
Assert-LastExit "La proyeccion historica en Neo4j fallo."

Write-Host "MongoDB: cargando lecturas, alertas e incidentes historicos..." -ForegroundColor Yellow
docker cp "$PSScriptRoot\seed-analitica-mongodb.js" mongodb_nosql:/tmp/seed-analitica-mongodb.js
Assert-LastExit "No se pudo copiar el script de MongoDB."
docker exec mongodb_nosql sh -c 'mongosh --quiet -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --file /tmp/seed-analitica-mongodb.js'
Assert-LastExit "La carga historica en MongoDB fallo."

Write-Host "PostgreSQL: registrando la ultima lectura de cada sensor..." -ForegroundColor Yellow
& "$PSScriptRoot\sincronizar-ultima-lectura.ps1"

Write-Host "Datos historicos cargados correctamente." -ForegroundColor Green
