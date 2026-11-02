$ErrorActionPreference = "Stop"

Write-Host "Aplicando el esquema/migraciones de PostgreSQL..." -ForegroundColor Yellow
Get-Content "$PSScriptRoot\init-postgres.sql" |
    docker exec -i postgres_relacional psql -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica

if ($LASTEXITCODE -ne 0) {
    throw "La migracion de PostgreSQL fallo."
}

Write-Host "Migracion aplicada correctamente." -ForegroundColor Green
