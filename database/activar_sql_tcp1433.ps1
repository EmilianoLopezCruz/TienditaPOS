# Script de configuración de SQL Server Express (MSSQL17.SQLEXPRESS) para TienditaPOS
# Ejecutar en PowerShell "Como Administrador".

$esAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole(
    [Security.Principal.WindowsBuiltInRole]::Administrator
)
if (-not $esAdmin) {
    Write-Host "❌ Este script debe ejecutarse en una ventana de PowerShell COMO ADMINISTRADOR." -ForegroundColor Red
    Write-Host "   Haz clic derecho sobre PowerShell -> 'Ejecutar como administrador' y vuelve a correrlo."
    exit 1
}

$base = "HKLM:\SOFTWARE\Microsoft\Microsoft SQL Server\MSSQL17.SQLEXPRESS\MSSQLServer"

Write-Host "1. Activando TCP/IP en puerto fijo 1433..." -ForegroundColor Cyan
Set-ItemProperty -Path "$base\SuperSocketNetLib\Tcp" -Name "Enabled" -Value 1
Set-ItemProperty -Path "$base\SuperSocketNetLib\Tcp\IPAll" -Name "TcpDynamicPorts" -Value ""
Set-ItemProperty -Path "$base\SuperSocketNetLib\Tcp\IPAll" -Name "TcpPort" -Value "1433"

Write-Host "2. Activando Modo Mixto (Windows + SQL Server Auth)..." -ForegroundColor Cyan
Set-ItemProperty -Path $base -Name "LoginMode" -Value 2

Write-Host "3. Habilitando usuario 'sa' con contraseña escolar '123456'..." -ForegroundColor Cyan
$connWin = New-Object System.Data.SqlClient.SqlConnection("Server=.\SQLEXPRESS;Integrated Security=True;TrustServerCertificate=True;Connection Timeout=5;")
$connWin.Open()
$cmd = $connWin.CreateCommand()
$cmd.CommandText = "ALTER LOGIN sa ENABLE; ALTER LOGIN sa WITH PASSWORD = N'123456', CHECK_POLICY = OFF;"
[void]$cmd.ExecuteNonQuery()
$connWin.Close()

Write-Host "4. Reiniciando servicio MSSQL`$SQLEXPRESS..." -ForegroundColor Cyan
Restart-Service -Name 'MSSQL$SQLEXPRESS' -Force
Start-Sleep -Seconds 2

Write-Host "5. Probando conexión TCP/IP a localhost:1433 (BD TienditaPOS)..." -ForegroundColor Cyan
try {
    $connSql = New-Object System.Data.SqlClient.SqlConnection("Server=localhost,1433;Database=TienditaPOS;User Id=sa;Password=123456;TrustServerCertificate=True;Connection Timeout=5;")
    $connSql.Open()
    $cmdTest = $connSql.CreateCommand()
    $cmdTest.CommandText = "SELECT COUNT(*) FROM Productos"
    $count = $cmdTest.ExecuteScalar()
    $connSql.Close()
    Write-Host "✅ ¡Conexión exitosa a TienditaPOS en localhost:1433! ($count productos encontrados)." -ForegroundColor Green
    Write-Host "   Ya puedes volver a correr TienditaPOS en Eclipse." -ForegroundColor Green
} catch {
    Write-Host "❌ Falló la prueba de conexión: $_" -ForegroundColor Red
}
