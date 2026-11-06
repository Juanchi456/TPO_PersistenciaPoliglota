$ErrorActionPreference = "Stop"

# Carga usuarios y sesiones de demostración en PostgreSQL. docker cp conserva
# los bytes UTF-8 (canalizar Get-Content hacia docker exec corrompe acentos y
# eñes en Windows PowerShell 5.1).

Write-Host "PostgreSQL: cargando usuarios y sesiones de prueba..." -ForegroundColor Yellow
docker cp "$PSScriptRoot\seed-usuarios-sesiones.sql" postgres_relacional:/tmp/seed-usuarios-sesiones.sql
if ($LASTEXITCODE -ne 0) {
    throw "No se pudo copiar el script de PostgreSQL."
}
docker exec postgres_relacional psql -q -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica -f /tmp/seed-usuarios-sesiones.sql
if ($LASTEXITCODE -ne 0) {
    throw "La carga de usuarios y sesiones fallo."
}

Write-Host "Usuarios y sesiones cargados correctamente." -ForegroundColor Green
