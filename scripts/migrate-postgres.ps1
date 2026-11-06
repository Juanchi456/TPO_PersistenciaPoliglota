$ErrorActionPreference = "Stop"

# Actualiza el esquema de una base PostgreSQL existente:
#   1) init-postgres.sql crea las tablas e índices que falten;
#   2) migrate-postgres.sql agrega columnas y ajusta restricciones en tablas ya creadas.
# docker cp conserva los bytes UTF-8; canalizar Get-Content hacia docker exec
# los recodifica en Windows PowerShell 5.1 y corrompe acentos y eñes.
foreach ($script in @("init-postgres.sql", "migrate-postgres.sql")) {
    Write-Host "PostgreSQL: aplicando $script..." -ForegroundColor Yellow
    docker cp "$PSScriptRoot\$script" "postgres_relacional:/tmp/$script"
    if ($LASTEXITCODE -ne 0) {
        throw "No se pudo copiar $script al contenedor de PostgreSQL."
    }
    docker exec postgres_relacional psql -q -v ON_ERROR_STOP=1 -U postgres -d tpo_logistica -f "/tmp/$script"
    if ($LASTEXITCODE -ne 0) {
        throw "Fallo $script."
    }
}

Write-Host "Esquema de PostgreSQL actualizado." -ForegroundColor Green
