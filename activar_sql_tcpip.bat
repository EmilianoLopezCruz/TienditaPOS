@echo off
title Habilitar TCP/IP en SQL Server para TienditaPOS (JDBC)
echo ============================================================================
echo  Habilitando protocolo TCP/IP (Puerto 1433) en SQL Server para TienditaPOS
echo  (Ejecute este archivo con clic derecho -^> "Ejecutar como administrador")
echo ============================================================================
echo.

set "SQL_SVC=MSSQL$SQLEXPRESS"
set "SQL_KEY=HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL17.SQLEXPRESS\MSSQLServer"
set "SQL_TARGET=.\SQLEXPRESS"

sc query "MSSQL$SQLEXPRESS" >nul 2>&1
if errorlevel 1 (
    set "SQL_SVC=MSSQLSERVER"
    set "SQL_KEY=HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL17.MSSQLSERVER\MSSQLServer"
    set "SQL_TARGET=localhost"
)

echo Instancia detectada: %SQL_SVC% (%SQL_TARGET%)
reg add "%SQL_KEY%\SuperSocketNetLib\Tcp" /v Enabled /t REG_DWORD /d 1 /f
reg add "%SQL_KEY%\SuperSocketNetLib\Tcp\IPAll" /v TcpPort /t REG_SZ /d 1433 /f
reg add "%SQL_KEY%\SuperSocketNetLib\Tcp\IPAll" /v TcpDynamicPorts /t REG_SZ /d "" /f
reg add "%SQL_KEY%" /v LoginMode /t REG_DWORD /d 2 /f

echo.
echo Reiniciando servicio SQL Server (%SQL_SVC%)...
net stop "%SQL_SVC%" /y
net start "%SQL_SVC%"

echo.
echo Configurando usuario SQL 'sa' (password 123456) para compatibilidad JDBC...
sqlcmd -S "%SQL_TARGET%" -E -C -Q "IF EXISTS (SELECT 1 FROM sys.sql_logins WHERE name = 'sa') BEGIN ALTER LOGIN sa ENABLE; ALTER LOGIN sa WITH PASSWORD = N'123456', CHECK_POLICY = OFF; END"

echo.
echo Abriendo puertos 8080 (Portal Web LAN) y 1433 (SQL Server) en Firewall de Windows...
netsh advfirewall firewall add rule name="TienditaPOS Web QR 8080" dir=in action=allow protocol=TCP localport=8080 >nul 2>&1
netsh advfirewall firewall add rule name="TienditaPOS SQL Server 1433" dir=in action=allow protocol=TCP localport=1433 >nul 2>&1

echo.
echo ============================================================================
echo  LISTO! Ahora TienditaPOS y JasperReports se conectaran directo a SQL Server.
echo ============================================================================
pause
