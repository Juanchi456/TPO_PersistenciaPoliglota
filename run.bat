@echo off
setlocal
cd /d "%~dp0"

echo ======================================================================
echo    Persistencia Poliglota - TPO Ingenieria de Datos II (UADE)
echo    PostgreSQL (Relacional) + MongoDB (Documental) + Neo4j (Grafos)
echo ======================================================================

echo.
echo [1/3] Verificando contenedores de Docker...
docker compose up -d postgres mongodb neo4j

echo.
echo [2/3] Compilando el proyecto localmente...
call mvnw.cmd compile
if %ERRORLEVEL% neq 0 (
    echo [ERROR] Fallo la compilacion.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo [3/3] Ejecutando la aplicacion en consola...
call mvnw.cmd exec:java
if %ERRORLEVEL% neq 0 (
    echo [ERROR] Error durante la ejecucion.
    pause
    exit /b %ERRORLEVEL%
)

endlocal
