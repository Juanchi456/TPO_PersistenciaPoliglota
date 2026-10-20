@REM ----------------------------------------------------------------------------
@REM Maven Wrapper Script for Windows
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "DIR=%~dp0"

if "%JAVA_HOME%"=="" (
    if exist "C:\Users\Juanchi\.jdks\jbr-21.0.11" (
        set "JAVA_HOME=C:\Users\Juanchi\.jdks\jbr-21.0.11"
    )
)

set "MAVEN_CMD=%DIR%.maven\apache-maven-3.9.6\bin\mvn.cmd"

if not exist "%MAVEN_CMD%" (
    echo [ERROR] No se encontro Maven en %MAVEN_CMD%
    exit /b 1
)

"%MAVEN_CMD%" %*
exit /b %ERRORLEVEL%
