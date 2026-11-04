$ErrorActionPreference = "Stop"

Write-Host "Aplicando normalizacion de sensores..." -ForegroundColor Yellow
Get-Content "$PSScriptRoot\migrate-monitoreo-sensores.sql" |
    docker exec -i postgres_relacional psql -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica

if ($LASTEXITCODE -ne 0) {
    throw "La migracion de sensores fallo."
}

Write-Host "Normalizacion de sensores aplicada correctamente." -ForegroundColor Green
