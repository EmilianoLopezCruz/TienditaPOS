@echo off
title TienditaPOS - Sistema de Punto de Venta
cd /d "%~dp0"

set "JFX_LIB="
if exist "D:\javafx-sdk-26.0.2\lib" set "JFX_LIB=D:\javafx-sdk-26.0.2\lib"
if "%JFX_LIB%"=="" if exist "%USERPROFILE%\Desktop\openjfx-21.0.12_windows-x64_bin-sdk\javafx-sdk-21.0.12\lib" set "JFX_LIB=%USERPROFILE%\Desktop\openjfx-21.0.12_windows-x64_bin-sdk\javafx-sdk-21.0.12\lib"
if "%JFX_LIB%"=="" if exist "C:\javafx-sdk-21\lib" set "JFX_LIB=C:\javafx-sdk-21\lib"
if "%JFX_LIB%"=="" if exist "%~dp0javafx-sdk-21\lib" set "JFX_LIB=%~dp0javafx-sdk-21\lib"

set "JAVA_BIN=java"
if exist "C:\Program Files\Java\jdk-21.0.12\bin\java.exe" set "JAVA_BIN=C:\Program Files\Java\jdk-21.0.12\bin\java.exe"

if "%JFX_LIB%"=="" (
  echo [!] No se encontro JavaFX 21 SDK automaticamente.
  echo     Coloque javafx-sdk-21 en el Escritorio o en C:\javafx-sdk-21\lib, o ejecute desde Eclipse con TienditaPOS.launch
  pause
  exit /b 1
)

echo Iniciando TienditaPOS...
"%JAVA_BIN%" ^
  -Djava.library.path=lib ^
  --module-path "bin;%JFX_LIB%;lib\core-3.5.3.jar;lib\javase-3.5.3.jar;lib\openpdf-1.3.39.jar;lib\jasperreports-6.21.3.jar" ^
  --class-path "lib/*" ^
  --add-modules javafx.controls,javafx.fxml,javafx.graphics,com.google.zxing,com.github.librepdf.openpdf,jasperreports ^
  -m TienditaPOS/application.Principal

if errorlevel 1 (
  echo.
  echo [!] Ocurrio un error al iniciar TienditaPOS.
  pause
)
