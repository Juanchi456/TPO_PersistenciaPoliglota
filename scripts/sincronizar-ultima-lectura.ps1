$ErrorActionPreference = "Stop"

# Registra en PostgreSQL (sensor.fecha_ultima_lectura y bateria_actual) la última
# lectura de cada sensor guardada en MongoDB. Lo llaman los seeds que cargan
# lecturas; la aplicación lo hace sola al simular lecturas.
# El SQL se genera dentro del contenedor de MongoDB y se copia con docker cp
# para no pasar texto por la consola de PowerShell.

function Assert-LastExit([string] $mensaje) {
    if ($LASTEXITCODE -ne 0) {
        throw $mensaje
    }
}

$temporal = Join-Path $env:TEMP "ultima-lectura.sql"

docker cp "$PSScriptRoot\ultima-lectura-mongodb.js" mongodb_nosql:/tmp/ultima-lectura-mongodb.js
Assert-LastExit "No se pudo copiar el script de MongoDB."
docker exec mongodb_nosql sh -c 'mongosh --quiet -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --file /tmp/ultima-lectura-mongodb.js'
Assert-LastExit "No se pudo calcular la última lectura de los sensores."
docker cp mongodb_nosql:/tmp/ultima-lectura.sql $temporal
Assert-LastExit "No se pudo copiar el resultado desde MongoDB."
docker cp $temporal postgres_relacional:/tmp/ultima-lectura.sql
Assert-LastExit "No se pudo copiar el resultado a PostgreSQL."
docker exec postgres_relacional psql -q -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica -f /tmp/ultima-lectura.sql
Assert-LastExit "No se pudo registrar la última lectura en PostgreSQL."
Remove-Item $temporal -ErrorAction SilentlyContinue
