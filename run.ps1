# Asegurar JAVA_HOME si no estuviese en la sesion actual
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $env:JAVA_HOME = "C:\Users\Juanchi\.jdks\jbr-21.0.11"
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
}

$scriptDir = if ($MyInvocation.MyCommand.Path) { Split-Path -Parent $MyInvocation.MyCommand.Path } else { (Get-Location).Path }
Set-Location $scriptDir

Write-Host "======================================================================" -ForegroundColor Cyan
Write-Host "   Persistencia Poliglota - TPO Ingenieria de Datos II (UADE)" -ForegroundColor Cyan
Write-Host "   PostgreSQL (Relacional) + MongoDB (Documental) + Neo4j (Grafos)" -ForegroundColor Cyan
Write-Host "======================================================================" -ForegroundColor Cyan

Write-Host "`n[1/3] Verificando motores de bases de datos en Docker..." -ForegroundColor Yellow
$postgresRunning = (docker ps -q -f "name=postgres_relacional" -f "status=running")
$mongoRunning = (docker ps -q -f "name=mongodb_nosql" -f "status=running")
$neo4jRunning = (docker ps -q -f "name=neo4j_nosql" -f "status=running")

if (-not $postgresRunning -or -not $mongoRunning -or -not $neo4jRunning) {
    Write-Host "Iniciando contenedores necesarios via docker compose..." -ForegroundColor Yellow
    docker compose up -d postgres mongodb neo4j
} else {
    Write-Host "Contenedores 'postgres_relacional', 'mongodb_nosql' y 'neo4j_nosql' ya estan activos." -ForegroundColor Green
}

Write-Host "`n[2/3] Compilando el proyecto localmente..." -ForegroundColor Yellow
& "$scriptDir\mvnw.cmd" compile
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] Fallo la compilacion." -ForegroundColor Red
    exit 1
}

Write-Host "`n[3/3] Ejecutando la aplicacion (terminal)..." -ForegroundColor Green
& "$scriptDir\mvnw.cmd" exec:java
