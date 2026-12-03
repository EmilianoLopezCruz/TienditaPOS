@echo off
setlocal enabledelayedexpansion
title TienditaPOS - Sistema de Punto de Venta
cd /d "%~dp0"

set "JFX_LIB="
if defined PATH_TO_FX (
  if exist "%PATH_TO_FX%\javafx.controls.jar" set "JFX_LIB=%PATH_TO_FX%"
  if "!JFX_LIB!"=="" if exist "%PATH_TO_FX%\lib\javafx.controls.jar" set "JFX_LIB=%PATH_TO_FX%\lib"
)
if "!JFX_LIB!"=="" (
  for /d %%D in ("D:\javafx-sdk*" "C:\javafx-sdk*" "C:\Program Files\Java\javafx-sdk*" "%~dp0javafx-sdk*" "%USERPROFILE%\Desktop\javafx-sdk*" "%USERPROFILE%\Downloads\javafx-sdk*") do (
    if "!JFX_LIB!"=="" if exist "%%~fD\lib\javafx.controls.jar" set "JFX_LIB=%%~fD\lib"
  )
)
if "!JFX_LIB!"=="" (
  for /d %%D in ("%USERPROFILE%\Desktop\openjfx*" "%USERPROFILE%\Downloads\openjfx*") do (
    for /d %%S in ("%%~fD\javafx-sdk*") do (
      if "!JFX_LIB!"=="" if exist "%%~fS\lib\javafx.controls.jar" set "JFX_LIB=%%~fS\lib"
    )
  )
)

set "JAVA_BIN=java"
if exist "C:\Program Files\Java\jdk-21.0.12\bin\java.exe" set "JAVA_BIN=C:\Program Files\Java\jdk-21.0.12\bin\java.exe"

if "!JFX_LIB!"=="" goto :no_jfx
if exist "bin\application\Principal.class" goto :lanzar

echo Compilando TienditaPOS por primera vez...
where python >nul 2>nul
if not errorlevel 1 (
  python build.py
  if errorlevel 1 goto :err_compilar
  goto :lanzar
)
where py >nul 2>nul
if not errorlevel 1 (
  py build.py
  if errorlevel 1 goto :err_compilar
  goto :lanzar
)
echo [!] Falta compilar bin/. Importe el proyecto en Eclipse o instale Python y ejecute build.py.
pause
exit /b 1

:lanzar
echo Iniciando TienditaPOS con JavaFX en !JFX_LIB!...
"%JAVA_BIN%" ^
  -Djava.library.path=lib ^
  --module-path "bin;!JFX_LIB!;lib\core-3.5.3.jar;lib\javase-3.5.3.jar;lib\openpdf-1.3.39.jar;lib\jasperreports-6.21.3.jar" ^
  --class-path "lib/*" ^
  --add-modules javafx.controls,javafx.fxml,javafx.graphics,com.google.zxing,com.github.librepdf.openpdf,jasperreports ^
  -m TienditaPOS/application.Principal

if errorlevel 1 (
  echo.
  echo [!] Ocurrio un error al iniciar TienditaPOS.
  pause
)
exit /b 0

:no_jfx
echo [!] No se encontro JavaFX SDK automaticamente.
echo     Defina PATH_TO_FX=C:\ruta\a\javafx-sdk\lib o coloque javafx-sdk en C:\javafx-sdk-21\lib.
echo     Tambien puede ejecutarlo directo en Eclipse: Importar Proyecto y Run Principal.java.
pause
exit /b 1

:err_compilar
echo [!] Error al compilar el proyecto.
pause
exit /b 1
