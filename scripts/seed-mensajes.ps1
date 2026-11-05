$ErrorActionPreference = "Stop"

# Carga las conversaciones de demostración en MongoDB (colección Mensajes).
# Las credenciales se toman de las variables de entorno del contenedor.

Write-Host "MongoDB: cargando conversaciones de demostracion..." -ForegroundColor Yellow
docker cp "$PSScriptRoot\seed-mensajes-mongodb.js" mongodb_nosql:/tmp/seed-mensajes-mongodb.js
if ($LASTEXITCODE -ne 0) {
    throw "No se pudo copiar el script de MongoDB."
}
docker exec mongodb_nosql sh -c 'mongosh --quiet -u "$MONGO_INITDB_ROOT_USERNAME" -p "$MONGO_INITDB_ROOT_PASSWORD" --authenticationDatabase admin --file /tmp/seed-mensajes-mongodb.js'
if ($LASTEXITCODE -ne 0) {
    throw "La carga de mensajes en MongoDB fallo."
}

Write-Host "Conversaciones cargadas correctamente." -ForegroundColor Green
