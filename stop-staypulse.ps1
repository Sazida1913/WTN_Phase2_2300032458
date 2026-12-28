<#
.SYNOPSIS
  Stops StayPulse services listening on their configured local ports (does NOT stop MySQL on 3306 or unrelated apps on 8080 unless -IncludeGateway is passed).
#>
param(
  [switch]$IncludeGateway,
  [switch]$IncludeFrontend
)

$ports = @(8081, 8082, 8083, 8084, 8085, 8086, 8087, 8761)
if ($IncludeGateway) { $ports += 8080 }
if ($IncludeFrontend) { $ports += 5173 }

foreach ($port in $ports) {
  $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
  foreach ($conn in $conns) {
    try {
      Stop-Process -Id $conn.OwningProcess -Force -ErrorAction Stop
      Write-Host "Stopped process $($conn.OwningProcess) on port $port" -ForegroundColor Yellow
    } catch {
      Write-Warning "Could not stop process $($conn.OwningProcess) on port $port : $($_.Exception.Message)"
    }
  }
}
Write-Host "Done." -ForegroundColor Green
