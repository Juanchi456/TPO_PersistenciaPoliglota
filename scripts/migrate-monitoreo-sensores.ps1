$ErrorActionPreference = "Stop"

Write-Host "Aplicando normalizacion de sensores..." -ForegroundColor Yellow
# docker cp conserva los bytes UTF-8; canalizar Get-Content hacia docker exec
# los recodifica en Windows PowerShell 5.1 y corrompe acentos y eñes.
docker cp "$PSScriptRoot\migrate-monitoreo-sensores.sql" postgres_relacional:/tmp/migrate-monitoreo-sensores.sql
if ($LASTEXITCODE -ne 0) {
    throw "No se pudo copiar el script al contenedor de PostgreSQL."
}
docker exec postgres_relacional psql -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica -f /tmp/migrate-monitoreo-sensores.sql

if ($LASTEXITCODE -ne 0) {
    throw "La migracion de sensores fallo."
}

Write-Host "Normalizacion de sensores aplicada correctamente." -ForegroundColor Green
