$ErrorActionPreference = "Stop"

Write-Host "Cargando reglas de monitoreo de prueba..." -ForegroundColor Yellow
Get-Content "$PSScriptRoot\migrate-reglas-prueba.sql" |
    docker exec -i postgres_relacional psql -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica

if ($LASTEXITCODE -ne 0) {
    throw "La carga de reglas de prueba fallo."
}

Write-Host "Reglas de prueba cargadas correctamente." -ForegroundColor Green
