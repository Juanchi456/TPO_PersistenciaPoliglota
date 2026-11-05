$ErrorActionPreference = "Stop"

Write-Host "Cargando reglas de monitoreo de prueba..." -ForegroundColor Yellow
# docker cp conserva los bytes UTF-8; canalizar Get-Content hacia docker exec
# los recodifica en Windows PowerShell 5.1 y corrompe acentos y eñes.
docker cp "$PSScriptRoot\migrate-reglas-prueba.sql" postgres_relacional:/tmp/migrate-reglas-prueba.sql
if ($LASTEXITCODE -ne 0) {
    throw "No se pudo copiar el script al contenedor de PostgreSQL."
}
docker exec postgres_relacional psql -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica -f /tmp/migrate-reglas-prueba.sql

if ($LASTEXITCODE -ne 0) {
    throw "La carga de reglas de prueba fallo."
}

Write-Host "Reglas de prueba cargadas correctamente." -ForegroundColor Green
