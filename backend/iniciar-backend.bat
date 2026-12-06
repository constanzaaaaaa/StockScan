@echo off
setlocal
set "BACKEND_DIR=%~dp0"

echo ============================================
echo          STOCKSCAN - BACKEND COMPLETO
echo ============================================
echo.

where java >nul 2>nul
if errorlevel 1 (
    echo ERROR: No se encontro Java. Instala JDK 17 y agregalo al PATH.
    pause
    exit /b 1
)

where mvn >nul 2>nul
if errorlevel 1 (
    echo ERROR: No se encontro Maven. Instala Maven 3.9 o superior y agregalo al PATH.
    pause
    exit /b 1
)

echo Iniciando microservicio de inventario en puerto 8081...
start "StockScan - Inventario (8081)" cmd /k "cd /d ""%BACKEND_DIR%ms-inventario"" && mvn spring-boot:run"

echo Iniciando microservicio de reportes en puerto 8082...
start "StockScan - Reportes (8082)" cmd /k "cd /d ""%BACKEND_DIR%ms-reportes"" && mvn spring-boot:run"

echo.
echo Se abrieron dos ventanas, una por cada microservicio.
echo Espera a que ambas muestren "Started Application".
echo No cierres esas ventanas mientras uses StockScan.
echo.
endlocal
