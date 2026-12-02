@echo off
title Habilitar TCP/IP en SQL Server 2025 para TienditaPOS (JDBC)
echo ============================================================================
echo  Habilitando protocolo TCP/IP (Puerto 1433) en SQL Server MSSQLSERVER...
echo  (Ejecute este archivo con clic derecho -^> "Ejecutar como administrador")
echo ============================================================================
echo.

reg add "HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL17.MSSQLSERVER\MSSQLServer\SuperSocketNetLib\Tcp" /v Enabled /t REG_DWORD /d 1 /f
reg add "HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL17.MSSQLSERVER\MSSQLServer\SuperSocketNetLib\Tcp\IPAll" /v TcpPort /t REG_SZ /d 1433 /f
reg add "HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL17.MSSQLSERVER\MSSQLServer\SuperSocketNetLib\Tcp\IPAll" /v TcpDynamicPorts /t REG_SZ /d "" /f
reg add "HKLM\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL17.MSSQLSERVER\MSSQLServer" /v LoginMode /t REG_DWORD /d 2 /f

echo.
echo Reiniciando servicio SQL Server (MSSQLSERVER)...
net stop MSSQLSERVER /y
net start MSSQLSERVER

echo.
echo Configurando usuario SQL 'sa' (password 123456) para compatibilidad JDBC...
sqlcmd -S localhost -C -Q "IF EXISTS (SELECT 1 FROM sys.sql_logins WHERE name = 'sa') BEGIN ALTER LOGIN sa ENABLE; ALTER LOGIN sa WITH PASSWORD = N'123456'; END"

echo.
echo Abriendo puertos 8080 (Portal Web LAN) y 1433 (SQL Server) en Firewall de Windows...
netsh advfirewall firewall add rule name="TienditaPOS Web QR 8080" dir=in action=allow protocol=TCP localport=8080 >nul 2>&1
netsh advfirewall firewall add rule name="TienditaPOS SQL Server 1433" dir=in action=allow protocol=TCP localport=1433 >nul 2>&1

echo.
echo ============================================================================
echo  LISTO! Ahora TienditaPOS y JasperReports se conectaran directo a SQL Server.
echo ============================================================================
pause
