$ErrorActionPreference = "Stop"

Write-Host "Aplicando migracion del cierre mensual de proveedores..." -ForegroundColor Yellow
Get-Content "$PSScriptRoot\migrate-finanzas-cierre-proveedores.sql" |
    docker exec -i postgres_relacional psql -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica

if ($LASTEXITCODE -ne 0) {
    throw "La migracion del cierre mensual de proveedores fallo."
}

Write-Host "Migracion del cierre mensual de proveedores aplicada correctamente." -ForegroundColor Green
