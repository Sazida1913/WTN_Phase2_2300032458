<#
.SYNOPSIS
  Reliably starts StayPulse services in dependency order with port-conflict detection,
  secure environment loading, MySQL readiness checks, HTTP health verification,
  secret-redacted startup logs, and post-startup API verification.
.PARAMETER IncludeExtended
  Also starts payment-service (8085), review-service (8086), and notification-service (8087).
.PARAMETER IncludeCloud
  Also starts eureka-server (8761) and api-gateway (8080, skipped cleanly on foreign port conflict).
.PARAMETER TimeoutSeconds
  Maximum seconds to wait for each backend service to pass its HTTP health check (default: 120).
.PARAMETER FrontendTimeoutSeconds
  Maximum seconds to wait for the React Vite dev server to respond (default: 60).
.PARAMETER SkipApiVerification
  Skips post-startup functional/security API verification probes.
.PARAMETER VerifyEmail
  Optional account email for live login verification (or set STAYPULSE_VERIFY_EMAIL env var).
.PARAMETER VerifyPassword
  Optional account password for live login verification (or set STAYPULSE_VERIFY_PASSWORD env var).
#>
param(
  [switch]$IncludeExtended,
  [switch]$IncludeCloud,
  [int]$TimeoutSeconds = 120,
  [int]$FrontendTimeoutSeconds = 60,
  [switch]$SkipApiVerification,
  [string]$VerifyEmail = $env:STAYPULSE_VERIFY_EMAIL,
  [string]$VerifyPassword = $env:STAYPULSE_VERIFY_PASSWORD
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($root)) {
  $root = (Get-Location).Path
}
$logDir = Join-Path $root "logs"
if (-not (Test-Path $logDir)) {
  New-Item -ItemType Directory -Path $logDir -Force | Out-Null
}

# Collect loaded secret values in memory ONLY for redaction (never logged or printed).
$script:SecretValues = New-Object System.Collections.Generic.HashSet[string]
$script:Results = New-Object System.Collections.Generic.List[object]
$script:ApiChecks = New-Object System.Collections.Generic.List[object]
$script:HasFatalFailure = $false

# ---------------------------------------------------------------------------
# Security & Logging Helpers
# ---------------------------------------------------------------------------
function Register-SecretValue {
  param([string]$Key, [string]$Value)
  if ([string]::IsNullOrWhiteSpace($Value)) { return }
  if ($Value.Length -lt 4) { return }
  if ($Key -match '(?i)(PASSWORD|SECRET|KEY|TOKEN)') {
    [void]$script:SecretValues.Add($Value)
    $trimmed = $Value.Trim()
    if ($trimmed.Length -ge 4) {
      [void]$script:SecretValues.Add($trimmed)
    }
  }
}

function Protect-SensitiveText {
  param([string]$Text)
  if ([string]::IsNullOrEmpty($Text)) { return $Text }
  $sanitized = $Text

  # Replace exact known secret values (longest first to avoid partial remnants).
  $ordered = $script:SecretValues | Sort-Object Length -Descending
  foreach ($sec in $ordered) {
    if (-not [string]::IsNullOrEmpty($sec)) {
      $sanitized = $sanitized.Replace($sec, "[REDACTED]")
    }
  }

  # Mask common credential/token patterns defensively.
  $sanitized = [regex]::Replace($sanitized, '(?i)(Authorization\s*:\s*Bearer\s+)[A-Za-z0-9\-\._~\+\/=]+', '$1[REDACTED]')
  $sanitized = [regex]::Replace($sanitized, '(?i)(X-Internal-Service-Key\s*:\s*)\S+', '$1[REDACTED]')
  $sanitized = [regex]::Replace($sanitized, '(?i)((?:DB_PASSWORD|JWT_SECRET|INTERNAL_SERVICE_KEY|RAZORPAY_KEY_SECRET|SERPAPI_KEY|spring\.datasource\.password|app\.jwt\.secret|app\.internal\.service-key)\s*[:=]\s*)[^\s,;''"]+', '$1[REDACTED]')
  $sanitized = [regex]::Replace($sanitized, '(?i)("password"\s*:\s*")[^"]*(")', '$1[REDACTED]$2')
  $sanitized = [regex]::Replace($sanitized, '(?i)("token"\s*:\s*")[^"]*(")', '$1[REDACTED]$2')
  return $sanitized
}

function Read-SharedTextTail {
  param([string]$Path, [int]$MaxLines = 80)
  if (-not (Test-Path $Path)) { return "" }
  try {
    $fs = [System.IO.File]::Open($Path, [System.IO.FileMode]::Open, [System.IO.FileAccess]::Read, [System.IO.FileShare]::ReadWrite)
    $sr = New-Object System.IO.StreamReader($fs, [System.Text.Encoding]::UTF8, $true)
    try {
      $content = $sr.ReadToEnd()
    } finally {
      $sr.Close()
      $fs.Close()
    }
    if ([string]::IsNullOrEmpty($content)) { return "" }
    $lines = $content -split "`r?`n"
    if ($lines.Count -gt $MaxLines) {
      $lines = $lines[($lines.Count - $MaxLines)..($lines.Count - 1)]
    }
    return ($lines -join [Environment]::NewLine)
  } catch {
    return "(Unable to read log file: $($_.Exception.Message))"
  }
}

function Write-StartupErrorLog {
  param(
    [string]$ServiceId,
    [string]$Reason,
    [string]$OutLogPath,
    [string]$ErrLogPath
  )
  $errorLogPath = Join-Path $logDir "$ServiceId.startup-error.log"
  $sb = New-Object System.Text.StringBuilder
  [void]$sb.AppendLine("=== StayPulse Startup Failure Report ===")
  [void]$sb.AppendLine("Timestamp : $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')")
  [void]$sb.AppendLine("Service   : $ServiceId")
  [void]$sb.AppendLine("Reason    : $(Protect-SensitiveText $Reason)")

  $errTail = Read-SharedTextTail -Path $ErrLogPath -MaxLines 80
  if (-not [string]::IsNullOrWhiteSpace($errTail)) {
    [void]$sb.AppendLine("`n--- stderr (tail) ---")
    [void]$sb.AppendLine((Protect-SensitiveText $errTail))
  }

  $outTail = Read-SharedTextTail -Path $OutLogPath -MaxLines 100
  if (-not [string]::IsNullOrWhiteSpace($outTail)) {
    [void]$sb.AppendLine("`n--- stdout (tail) ---")
    [void]$sb.AppendLine((Protect-SensitiveText $outTail))
  }

  [System.IO.File]::WriteAllText($errorLogPath, $sb.ToString(), [System.Text.Encoding]::UTF8)
  return $errorLogPath
}

function Sanitize-LogFileInPlace {
  param([string]$Path)
  if (-not (Test-Path $Path)) { return }
  try {
    $raw = Read-SharedTextTail -Path $Path -MaxLines 5000
    if ([string]::IsNullOrEmpty($raw)) { return }
    $clean = Protect-SensitiveText $raw
    if ($clean -ne $raw) {
      [System.IO.File]::WriteAllText($Path, $clean, [System.Text.Encoding]::UTF8)
    }
  } catch {
    # Ignore if file handle is actively held by running child process.
  }
}

function Get-SecretFingerprint {
  param([string]$Value)
  if ([string]::IsNullOrEmpty($Value)) { return "" }
  $sha = [System.Security.Cryptography.SHA256]::Create()
  try {
    $bytes = [System.Text.Encoding]::UTF8.GetBytes($Value)
    $hash = $sha.ComputeHash($bytes)
    return ([BitConverter]::ToString($hash).Replace("-", "").Substring(0, 12))
  } finally {
    $sha.Dispose()
  }
}

# ---------------------------------------------------------------------------
# Environment File Parsing & Validation
# ---------------------------------------------------------------------------
function Read-DotEnvFile {
  param([string]$FilePath)
  $vars = @{}
  if (-not (Test-Path $FilePath)) { return $vars }
  $raw = [System.IO.File]::ReadAllText($FilePath, [System.Text.Encoding]::UTF8)
  foreach ($line in ($raw -split "`r?`n")) {
    $trimmed = $line.Trim()
    if ([string]::IsNullOrEmpty($trimmed) -or $trimmed.StartsWith("#")) { continue }
    # Strict key pattern so '=' inside Base64 secrets is preserved accurately.
    if ($trimmed -match '^([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
      $key = $matches[1].Trim()
      $val = $matches[2].Trim()
      if ($val.Length -ge 2) {
        if (($val.StartsWith('"') -and $val.EndsWith('"')) -or ($val.StartsWith("'") -and $val.EndsWith("'"))) {
          $val = $val.Substring(1, $val.Length - 2)
        }
      }
      $vars[$key] = $val
      Register-SecretValue -Key $key -Value $val
    }
  }
  return $vars
}

function Get-OsEnvValue {
  param([string]$Name)
  foreach ($scope in @("Process", "User", "Machine")) {
    $v = [Environment]::GetEnvironmentVariable($Name, $scope)
    if (-not [string]::IsNullOrEmpty($v)) {
      Register-SecretValue -Key $Name -Value $v
      return $v
    }
  }
  return $null
}

function Get-ServiceEnvMap {
  param([string]$ServiceDir, [hashtable]$RootEnv)
  $envPath = Join-Path (Join-Path $root $ServiceDir) ".env"
  $svcEnv = Read-DotEnvFile -FilePath $envPath
  $merged = @{}

  # Precedence (lowest -> highest): root .env < service .env < OS env vars (for keys defined in either).
  $allKeys = New-Object System.Collections.Generic.HashSet[string]
  foreach ($k in $RootEnv.Keys) { [void]$allKeys.Add($k) }
  foreach ($k in $svcEnv.Keys) { [void]$allKeys.Add($k) }
  foreach ($k in @("DB_PASSWORD", "JWT_SECRET", "INTERNAL_SERVICE_KEY", "CORS_ALLOWED_ORIGINS", "EUREKA_ENABLED", "EUREKA_URL", "HOTEL_SERVICE_URL", "ROOM_SERVICE_URL", "BOOKING_SERVICE_URL", "KAFKA_BOOTSTRAP_SERVERS", "KAFKA_AUTO_STARTUP", "JWT_EXPIRATION_MS", "SERPAPI_KEY", "OSM_ENABLED", "RAZORPAY_KEY_ID", "RAZORPAY_KEY_SECRET")) {
    [void]$allKeys.Add($k)
  }

  foreach ($k in $allKeys) {
    $osVal = Get-OsEnvValue -Name $k
    if ($null -ne $osVal) {
      $merged[$k] = $osVal
    } elseif ($svcEnv.ContainsKey($k)) {
      $merged[$k] = $svcEnv[$k]
    } elseif ($RootEnv.ContainsKey($k)) {
      $merged[$k] = $RootEnv[$k]
    }
  }
  return $merged
}

function Test-JwtSecretStrength {
  param([string]$Secret)
  if ([string]::IsNullOrWhiteSpace($Secret)) { return $false }
  $trimmed = $Secret.Trim()
  try {
    $decoded = [Convert]::FromBase64String($trimmed)
    if ($decoded.Length -ge 32) { return $true }
  } catch {
    # Fall through to raw UTF-8 byte length check (matches JwtService.java).
  }
  return ([System.Text.Encoding]::UTF8.GetByteCount($trimmed) -ge 32)
}

function Test-BackendEnvironment {
  param([array]$Services, [hashtable]$RootEnv)
  $errors = New-Object System.Collections.Generic.List[string]
  $dbHashes = @{}
  $jwtHashes = @{}
  $intHashes = @{}

  foreach ($svc in $Services) {
    if (-not $svc.RequiresEnv) { continue }
    $envMap = Get-ServiceEnvMap -ServiceDir $svc.Dir -RootEnv $RootEnv
    $svc.EnvMap = $envMap

    foreach ($reqKey in $svc.RequiredKeys) {
      $val = $envMap[$reqKey]
      if ([string]::IsNullOrWhiteSpace($val)) {
        [void]$errors.Add("$($svc.Id): missing required variable '$reqKey' (set it in $($svc.Dir)\.env or OS environment).")
      } elseif ($val -match '(?i)replace_with_') {
        [void]$errors.Add("$($svc.Id): '$reqKey' still contains a placeholder value in $($svc.Dir)\.env.")
      }
    }

    if ($envMap.ContainsKey("DB_PASSWORD") -and -not [string]::IsNullOrWhiteSpace($envMap["DB_PASSWORD"])) {
      $dbHashes[$svc.Id] = Get-SecretFingerprint $envMap["DB_PASSWORD"]
    }
    if ($envMap.ContainsKey("JWT_SECRET") -and -not [string]::IsNullOrWhiteSpace($envMap["JWT_SECRET"])) {
      if (-not (Test-JwtSecretStrength $envMap["JWT_SECRET"])) {
        [void]$errors.Add("$($svc.Id): 'JWT_SECRET' must be at least 256 bits (32 bytes).")
      }
      $jwtHashes[$svc.Id] = Get-SecretFingerprint $envMap["JWT_SECRET"]
    }
    if ($svc.RequiredKeys -contains "INTERNAL_SERVICE_KEY" -and -not [string]::IsNullOrWhiteSpace($envMap["INTERNAL_SERVICE_KEY"])) {
      $intHashes[$svc.Id] = Get-SecretFingerprint $envMap["INTERNAL_SERVICE_KEY"]
    }
  }

  # Cross-service consistency checks (comparing hashes only, never values).
  $uniqueJwt = @($jwtHashes.Values | Select-Object -Unique)
  if ($uniqueJwt.Count -gt 1) {
    [void]$errors.Add("JWT_SECRET mismatch across backend services! All services must share the exact same JWT_SECRET or authentication will fail with 401.")
  }
  $uniqueInt = @($intHashes.Values | Select-Object -Unique)
  if ($uniqueInt.Count -gt 1) {
    [void]$errors.Add("INTERNAL_SERVICE_KEY mismatch across services! room-service, booking-service (and payment-service) must share the same key.")
  }
  $uniqueDb = @($dbHashes.Values | Select-Object -Unique)
  if ($uniqueDb.Count -gt 1) {
    Write-Warning "DB_PASSWORD differs across services (this is fine only if each database uses different credentials)."
  }

  return $errors
}

# ---------------------------------------------------------------------------
# Network, Process Ownership & Health Helpers
# ---------------------------------------------------------------------------
function Test-TcpPortOpen {
  param([string]$HostName = "127.0.0.1", [int]$Port, [int]$TimeoutMs = 1500)
  $client = New-Object System.Net.Sockets.TcpClient
  try {
    $iar = $client.BeginConnect($HostName, $Port, $null, $null)
    $wait = $iar.AsyncWaitHandle.WaitOne($TimeoutMs, $false)
    if (-not $wait) { return $false }
    $client.EndConnect($iar)
    return $true
  } catch {
    return $false
  } finally {
    $client.Close()
  }
}

function Get-ListeningPortInfo {
  param([int]$Port)
  $pids = New-Object System.Collections.Generic.List[int]
  try {
    $conns = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    if ($conns) {
      foreach ($c in $conns) {
        if ($c.OwningProcess -and -not $pids.Contains([int]$c.OwningProcess)) {
          [void]$pids.Add([int]$c.OwningProcess)
        }
      }
    }
  } catch {
    # Fallback to netstat below.
  }

  if ($pids.Count -eq 0) {
    try {
      $lines = netstat -ano -p TCP 2>$null
      foreach ($line in $lines) {
        if ($line -match "^\s*TCP\s+\S+:$Port\s+\S+\s+LISTENING\s+(\d+)\s*$") {
          $p = [int]$matches[1]
          if ($p -gt 0 -and -not $pids.Contains($p)) {
            [void]$pids.Add($p)
          }
        }
      }
    } catch {}
  }

  if ($pids.Count -eq 0) { return $null }

  $ownerPid = $pids[0]
  $procName = "unknown"
  $cmdLine = ""
  try {
    $proc = Get-Process -Id $ownerPid -ErrorAction SilentlyContinue
    if ($proc) { $procName = $proc.ProcessName }
  } catch {}
  try {
    $cim = Get-CimInstance Win32_Process -Filter "ProcessId=$ownerPid" -ErrorAction SilentlyContinue
    if ($cim -and $cim.CommandLine) { $cmdLine = $cim.CommandLine }
  } catch {}

  return @{
    Port        = $Port
    Pid         = $ownerPid
    ProcessName = $procName
    CommandLine = $cmdLine
  }
}

function Find-BootingStayPulseProcess {
  param([hashtable]$Service)
  $dirPath = (Join-Path $root $Service.Dir).ToLowerInvariant()
  try {
    $procs = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue
    foreach ($p in $procs) {
      if ($p.ProcessId -eq $PID) { continue }
      $cmd = if ($p.CommandLine) { $p.CommandLine } else { "" }
      if ([string]::IsNullOrEmpty($cmd)) { continue }
      $cmdLower = $cmd.ToLowerInvariant()

      # Never match idle 'powershell.exe -NoExit' wrapper windows left over from crashed/stopped runs.
      if ($p.Name -notmatch '(?i)^(java|node|cmd)\.exe$') { continue }
      if ($Service.MatchToken -and $cmdLower.Contains($Service.MatchToken.ToLowerInvariant())) {
        return @{ Pid = [int]$p.ProcessId; Name = $p.Name; CommandLine = $cmd }
      }
      if ($cmdLower.Contains($dirPath) -and ($cmdLower -match 'mvnw|spring-boot|vite|npm')) {
        return @{ Pid = [int]$p.ProcessId; Name = $p.Name; CommandLine = $cmd }
      }
    }
  } catch {}
  return $null
}

function Test-ProcessIsStayPulse {
  param([hashtable]$Service, [hashtable]$PortInfo)
  if ($null -eq $PortInfo) { return $false }
  $cmdLower = $PortInfo.CommandLine.ToLowerInvariant()
  $dirLower = (Join-Path $root $Service.Dir).ToLowerInvariant()

  if (-not [string]::IsNullOrEmpty($cmdLower)) {
    if ($Service.MatchToken -and $cmdLower.Contains($Service.MatchToken.ToLowerInvariant())) { return $true }
    if ($cmdLower.Contains($dirLower)) { return $true }
  }

  # Fallback when command line is unavailable/elevated: verify HTTP health signature strictly.
  if (-not [string]::IsNullOrEmpty($Service.HealthUrl) -and -not [string]::IsNullOrEmpty($Service.HealthSignature)) {
    $probe = Invoke-HttpProbe -Url $Service.HealthUrl -TimeoutSec 3
    if ($probe.StatusCode -eq 200 -and $probe.Body -and $probe.Body.IndexOf($Service.HealthSignature, [System.StringComparison]::OrdinalIgnoreCase) -ge 0) {
      return $true
    }
  }
  return $false
}

function Invoke-HttpProbe {
  param(
    [string]$Url,
    [string]$Method = "GET",
    [string]$Body = $null,
    [hashtable]$Headers = @{},
    [int]$TimeoutSec = 5
  )
  try {
    $params = @{
      Uri             = $Url
      Method          = $Method
      UseBasicParsing = $true
      TimeoutSec      = $TimeoutSec
      ErrorAction     = "Stop"
    }
    if ($Headers -and $Headers.Count -gt 0) {
      $params["Headers"] = $Headers
    }
    if ($Method -notin @("GET", "HEAD") -and -not [string]::IsNullOrEmpty($Body)) {
      $params["Body"] = $Body
      $params["ContentType"] = "application/json"
    }
    $resp = Invoke-WebRequest @params
    return @{
      StatusCode = [int]$resp.StatusCode
      Body       = [string]$resp.Content
      Error      = $null
    }
  } catch {
    $statusCode = 0
    $respBody = ""
    $webResp = $_.Exception.Response
    if ($null -ne $webResp) {
      try { $statusCode = [int]$webResp.StatusCode.value__ } catch {}
      try {
        $stream = $webResp.GetResponseStream()
        if ($stream) {
          $sr = New-Object System.IO.StreamReader($stream)
          $respBody = $sr.ReadToEnd()
          $sr.Close()
        }
      } catch {}
    }
    return @{
      StatusCode = $statusCode
      Body       = $respBody
      Error      = $_.Exception.Message
    }
  }
}

function Test-ServiceHealthy {
  param([hashtable]$Service)
  $probe = Invoke-HttpProbe -Url $Service.HealthUrl -TimeoutSec 4
  if ($probe.StatusCode -ne 200) {
    return $false
  }
  if (-not [string]::IsNullOrEmpty($Service.HealthSignature)) {
    return ($null -ne $probe.Body -and $probe.Body.IndexOf($Service.HealthSignature, [System.StringComparison]::OrdinalIgnoreCase) -ge 0)
  }
  return $true
}

function Add-ServiceResult {
  param(
    [string]$Name,
    [int]$Port,
    [string]$Status,
    [string]$PidText,
    [string]$Details
  )
  [void]$script:Results.Add([pscustomobject]@{
    Service = $Name
    Port    = $Port
    Status  = $Status
    PID     = $PidText
    Details = (Protect-SensitiveText $Details)
  })
}

# ---------------------------------------------------------------------------
# Prerequisite & MySQL Checks
# ---------------------------------------------------------------------------
function Test-RuntimePrerequisites {
  $ok = $true
  if (-not (Get-Command "java.exe" -ErrorAction SilentlyContinue) -and -not (Get-Command "java" -ErrorAction SilentlyContinue)) {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
      $env:Path = "$(Join-Path $env:JAVA_HOME 'bin');$env:Path"
    } else {
      Write-Host "ERROR: Java 21 not found in PATH or JAVA_HOME." -ForegroundColor Red
      $ok = $false
    }
  }
  if (-not (Get-Command "npm.cmd" -ErrorAction SilentlyContinue)) {
    Write-Host "ERROR: npm.cmd (Node.js) not found in PATH." -ForegroundColor Red
    $ok = $false
  }
  return $ok
}

function Ensure-MySqlReady {
  Write-Host "`n[1/4] Checking MySQL (localhost:3306)..." -ForegroundColor Cyan

  $mysqlService = $null
  try {
    $mysqlService = Get-Service -Name "MySQL*" -ErrorAction SilentlyContinue | Select-Object -First 1
  } catch {
    # Non-elevated or restricted Service Control Manager; fall back to TCP check.
  }

  if ($mysqlService -and $mysqlService.StartType -eq "Manual") {
    Write-Host "  INFO: Windows service '$($mysqlService.Name)' is set to Manual startup." -ForegroundColor Yellow
    Write-Host "        To auto-start MySQL after every Windows restart, run in Admin PowerShell:" -ForegroundColor DarkYellow
    Write-Host "        Set-Service -Name $($mysqlService.Name) -StartupType Automatic" -ForegroundColor DarkYellow
  }

  if (Test-TcpPortOpen -HostName "127.0.0.1" -Port 3306 -TimeoutMs 1500) {
    Write-Host "  MySQL (3306) -> READY" -ForegroundColor Green
    return $true
  }

  if ($mysqlService -and $mysqlService.Status -ne "Running") {
    Write-Host "  MySQL service '$($mysqlService.Name)' is $($mysqlService.Status). Attempting to start..." -ForegroundColor Yellow
    try {
      Start-Service -Name $mysqlService.Name -ErrorAction Stop
    } catch {
      Write-Host "  FAILED: Could not start '$($mysqlService.Name)': $($_.Exception.Message)" -ForegroundColor Red
      Write-Host "  Start MySQL manually in an Admin PowerShell: Start-Service $($mysqlService.Name)" -ForegroundColor Yellow
      return $false
    }
  }

  $deadline = (Get-Date).AddSeconds(30)
  while ((Get-Date) -lt $deadline) {
    if (Test-TcpPortOpen -HostName "127.0.0.1" -Port 3306 -TimeoutMs 1500) {
      Write-Host "  MySQL (3306) -> READY" -ForegroundColor Green
      return $true
    }
    Start-Sleep -Seconds 2
  }

  Write-Host "  FAILED: MySQL is not reachable on localhost:3306 after 30s." -ForegroundColor Red
  return $false
}

# ---------------------------------------------------------------------------
# Service Launch & Health Monitoring
# ---------------------------------------------------------------------------
function Start-ManagedService {
  param([hashtable]$Service)

  $fullDir = Join-Path $root $Service.Dir
  if (-not (Test-Path $fullDir)) {
    $msg = "Directory not found: $fullDir"
    Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($msg)" -ForegroundColor Red
    Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "-" -Details $msg
    if (-not $Service.Optional) { $script:HasFatalFailure = $true }
    return $false
  }

  # 1) Check if port is already listening (distinguish StayPulse vs unrelated app).
  $portInfo = Get-ListeningPortInfo -Port $Service.Port
  if ($null -ne $portInfo) {
    if (Test-ProcessIsStayPulse -Service $Service -PortInfo $portInfo) {
      if (Test-ServiceHealthy -Service $Service) {
        Write-Host "  $($Service.Id) ($($Service.Port)) -> ALREADY RUNNING (PID $($portInfo.Pid))" -ForegroundColor Green
        Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "ALREADY RUNNING" -PidText "$($portInfo.Pid)" -Details "Health check passed"
        return $true
      }
      # Wait briefly in case an already-launched StayPulse service is still finishing boot.
      Write-Host "  $($Service.Id) ($($Service.Port)) port bound by StayPulse (PID $($portInfo.Pid)), waiting for health..." -ForegroundColor Yellow
      $waitDeadline = (Get-Date).AddSeconds(30)
      while ((Get-Date) -lt $waitDeadline) {
        if (Test-ServiceHealthy -Service $Service) {
          Write-Host "  $($Service.Id) ($($Service.Port)) -> ALREADY RUNNING (PID $($portInfo.Pid))" -ForegroundColor Green
          Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "ALREADY RUNNING" -PidText "$($portInfo.Pid)" -Details "Health check passed"
          return $true
        }
        Start-Sleep -Seconds 2
      }
      $reason = "StayPulse PID $($portInfo.Pid) holds port $($Service.Port) but health check failed ($($Service.HealthUrl))."
      $errFile = Write-StartupErrorLog -ServiceId $Service.Id -Reason $reason -OutLogPath (Join-Path $logDir "$($Service.Id).out.log") -ErrLogPath (Join-Path $logDir "$($Service.Id).err.log")
      Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($reason)" -ForegroundColor Red
      Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "$($portInfo.Pid)" -Details "See logs\$(Split-Path $errFile -Leaf)"
      if (-not $Service.Optional) { $script:HasFatalFailure = $true }
      return $false
    } else {
      $reason = "Port conflict: unrelated process '$($portInfo.ProcessName)' (PID $($portInfo.Pid)) is using port $($Service.Port). Not stopped."
      $errFile = Write-StartupErrorLog -ServiceId $Service.Id -Reason $reason -OutLogPath "" -ErrLogPath ""
      Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($reason)" -ForegroundColor Red
      Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "$($portInfo.Pid)" -Details "Port conflict ($($portInfo.ProcessName)); not stopped"
      if (-not $Service.Optional) { $script:HasFatalFailure = $true }
      return $false
    }
  }

  # 2) Prevent duplicate startup if a matching StayPulse process is already booting without binding port yet.
  $booting = Find-BootingStayPulseProcess -Service $Service
  if ($null -ne $booting) {
    Write-Host "  $($Service.Id) ($($Service.Port)) is already starting (PID $($booting.Pid)). Waiting for health..." -ForegroundColor Yellow
    $deadline = (Get-Date).AddSeconds($Service.TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
      if (Test-ServiceHealthy -Service $Service) {
        $liveInfo = Get-ListeningPortInfo -Port $Service.Port
        $livePid = if ($liveInfo) { "$($liveInfo.Pid)" } else { "$($booting.Pid)" }
        Write-Host "  $($Service.Id) ($($Service.Port)) -> ALREADY RUNNING (PID $livePid)" -ForegroundColor Green
        Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "ALREADY RUNNING" -PidText $livePid -Details "Existing startup completed"
        return $true
      }
      Start-Sleep -Seconds 2
    }
    $reason = "Existing startup process (PID $($booting.Pid)) did not pass health check within $($Service.TimeoutSeconds)s."
    $errFile = Write-StartupErrorLog -ServiceId $Service.Id -Reason $reason -OutLogPath (Join-Path $logDir "$($Service.Id).out.log") -ErrLogPath (Join-Path $logDir "$($Service.Id).err.log")
    Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($reason)" -ForegroundColor Red
    Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "$($booting.Pid)" -Details "See logs\$(Split-Path $errFile -Leaf)"
    if (-not $Service.Optional) { $script:HasFatalFailure = $true }
    return $false
  }

  # 3) Prepare per-service logs.
  $outLog = Join-Path $logDir "$($Service.Id).out.log"
  $errLog = Join-Path $logDir "$($Service.Id).err.log"
  $startupErrLog = Join-Path $logDir "$($Service.Id).startup-error.log"
  if (Test-Path $startupErrLog) { Remove-Item $startupErrLog -Force -ErrorAction SilentlyContinue }
  [System.IO.File]::WriteAllText($outLog, "", [System.Text.Encoding]::UTF8)
  [System.IO.File]::WriteAllText($errLog, "", [System.Text.Encoding]::UTF8)

  Write-Host "  Starting $($Service.Id) ($($Service.Port))..." -ForegroundColor Cyan

  # 4) Pass env vars securely via inherited process environment (never on CLI arguments).
  $savedEnv = @{}
  $proc = $null
  try {
    if ($Service.EnvMap) {
      foreach ($k in $Service.EnvMap.Keys) {
        $savedEnv[$k] = [Environment]::GetEnvironmentVariable($k, "Process")
        [Environment]::SetEnvironmentVariable($k, [string]$Service.EnvMap[$k], "Process")
      }
    }

    $proc = Start-Process -FilePath "cmd.exe" `
      -ArgumentList @("/c", $Service.Command) `
      -WorkingDirectory $fullDir `
      -WindowStyle Hidden `
      -RedirectStandardOutput $outLog `
      -RedirectStandardError $errLog `
      -PassThru
  } catch {
    $reason = "Failed to launch process: $($_.Exception.Message)"
    $errFile = Write-StartupErrorLog -ServiceId $Service.Id -Reason $reason -OutLogPath $outLog -ErrLogPath $errLog
    Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($reason)" -ForegroundColor Red
    Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "-" -Details "See logs\$(Split-Path $errFile -Leaf)"
    if (-not $Service.Optional) { $script:HasFatalFailure = $true }
    return $false
  } finally {
    # Immediately restore parent process environment so secrets don't leak across services.
    foreach ($k in $savedEnv.Keys) {
      [Environment]::SetEnvironmentVariable($k, $savedEnv[$k], "Process")
    }
  }

  # 5) Wait for real HTTP health check (fail fast if process exits early).
  $deadline = (Get-Date).AddSeconds($Service.TimeoutSeconds)
  while ((Get-Date) -lt $deadline) {
    if (Test-ServiceHealthy -Service $Service) {
      $liveInfo = Get-ListeningPortInfo -Port $Service.Port
      if ($liveInfo -and -not (Test-ProcessIsStayPulse -Service $Service -PortInfo $liveInfo)) {
        $reason = "Port $($Service.Port) was claimed by unrelated process '$($liveInfo.ProcessName)' (PID $($liveInfo.Pid))."
        $errFile = Write-StartupErrorLog -ServiceId $Service.Id -Reason $reason -OutLogPath $outLog -ErrLogPath $errLog
        Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($reason)" -ForegroundColor Red
        Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "$($liveInfo.Pid)" -Details "Port conflict; see logs\$(Split-Path $errFile -Leaf)"
        if (-not $Service.Optional) { $script:HasFatalFailure = $true }
        return $false
      }
      $livePid = if ($liveInfo) { "$($liveInfo.Pid)" } else { "$($proc.Id)" }
      Write-Host "  $($Service.Id) ($($Service.Port)) -> RUNNING (PID $livePid)" -ForegroundColor Green
      Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "RUNNING" -PidText $livePid -Details "Health OK ($($Service.HealthUrl))"
      return $true
    }

    if ($proc.HasExited) {
      Start-Sleep -Milliseconds 300
      Sanitize-LogFileInPlace -Path $outLog
      Sanitize-LogFileInPlace -Path $errLog
      $reason = "Process exited prematurely with exit code $($proc.ExitCode)."
      $errFile = Write-StartupErrorLog -ServiceId $Service.Id -Reason $reason -OutLogPath $outLog -ErrLogPath $errLog
      Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($reason) Log: logs\$(Split-Path $errFile -Leaf)" -ForegroundColor Red
      Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "$($proc.Id)" -Details "Exit $($proc.ExitCode); logs\$(Split-Path $errFile -Leaf)"
      if (-not $Service.Optional) { $script:HasFatalFailure = $true }
      return $false
    }

    Start-Sleep -Seconds 2
  }

  $reason = "Timed out after $($Service.TimeoutSeconds)s waiting for healthy response at $($Service.HealthUrl)."
  $errFile = Write-StartupErrorLog -ServiceId $Service.Id -Reason $reason -OutLogPath $outLog -ErrLogPath $errLog
  Write-Host "  $($Service.Id) ($($Service.Port)) -> FAILED ($reason) Log: logs\$(Split-Path $errFile -Leaf)" -ForegroundColor Red
  Add-ServiceResult -Name $Service.Id -Port $Service.Port -Status "FAILED" -PidText "$($proc.Id)" -Details "Timeout; logs\$(Split-Path $errFile -Leaf)"
  if (-not $Service.Optional) { $script:HasFatalFailure = $true }
  return $false
}

# ---------------------------------------------------------------------------
# Post-Startup API Verification (No fake bypasses, no DB mutations)
# ---------------------------------------------------------------------------
function Add-ApiCheck {
  param([string]$Check, [bool]$Passed, [string]$Details)
  [void]$script:ApiChecks.Add([pscustomobject]@{
    Check   = $Check
    Status  = if ($Passed) { "PASS" } else { "FAIL" }
    Details = (Protect-SensitiveText $Details)
  })
  $color = if ($Passed) { "Green" } else { "Red" }
  $label = if ($Passed) { "PASS" } else { "FAIL" }
  Write-Host "  [$label] $Check - $(Protect-SensitiveText $Details)" -ForegroundColor $color
  if (-not $Passed) { $script:HasFatalFailure = $true }
}

function Invoke-ApiVerification {
  Write-Host "`n[4/4] Verifying core APIs (auth, hotel search, room availability, booking security)..." -ForegroundColor Cyan

  # 1) Auth security: unauthenticated /api/users/me must return 401
  $meUnauth = Invoke-HttpProbe -Url "http://localhost:8081/api/users/me" -TimeoutSec 15
  $meDetail = if ($meUnauth.StatusCode -eq 0) { "HTTP 0 ($($meUnauth.Error))" } else { "HTTP $($meUnauth.StatusCode) (expected 401 without token)" }
  Add-ApiCheck -Check "Auth Guard (/api/users/me)" -Passed ($meUnauth.StatusCode -eq 401) -Details $meDetail

  # 2) Auth login endpoint: invalid credentials must return 401 (proves MySQL + BCrypt + endpoint active)
  $badLoginBody = '{"email":"invalid-probe@staypulse.local","password":"invalid-probe-password"}'
  $badLogin = Invoke-HttpProbe -Url "http://localhost:8081/api/auth/login" -Method "POST" -Body $badLoginBody -TimeoutSec 15
  $loginDetail = if ($badLogin.StatusCode -eq 0) { "HTTP 0 ($($badLogin.Error))" } else { "HTTP $($badLogin.StatusCode) (expected 401 for bad credentials)" }
  Add-ApiCheck -Check "Login Endpoint (/api/auth/login)" -Passed ($badLogin.StatusCode -eq 401) -Details $loginDetail

  # Optional authenticated verification if user supplied credentials via params or env vars.
  $token = $null
  if (-not [string]::IsNullOrWhiteSpace($VerifyEmail) -and -not [string]::IsNullOrWhiteSpace($VerifyPassword)) {
    Register-SecretValue -Key "VERIFY_PASSWORD" -Value $VerifyPassword
    $loginPayload = (@{ email = $VerifyEmail; password = $VerifyPassword } | ConvertTo-Json -Compress)
    $loginRes = Invoke-HttpProbe -Url "http://localhost:8081/api/auth/login" -Method "POST" -Body $loginPayload -TimeoutSec 15
    $loginOk = $false
    if ($loginRes.StatusCode -eq 200) {
      try {
        $json = $loginRes.Body | ConvertFrom-Json
        if (-not [string]::IsNullOrWhiteSpace($json.token)) {
          $token = [string]$json.token
          Register-SecretValue -Key "JWT_TOKEN" -Value $token
          $loginOk = $true
        }
      } catch {}
    }
    $authLoginDetail = if ($loginRes.StatusCode -eq 0) { "HTTP 0 ($($loginRes.Error))" } else { "HTTP $($loginRes.StatusCode)" }
    Add-ApiCheck -Check "Login (provided credentials)" -Passed $loginOk -Details $authLoginDetail

    if ($token) {
      $meAuth = Invoke-HttpProbe -Url "http://localhost:8081/api/users/me" -Headers @{ Authorization = "Bearer $token" } -TimeoutSec 15
      Add-ApiCheck -Check "Authenticated Profile (/api/users/me)" -Passed ($meAuth.StatusCode -eq 200) -Details "HTTP $($meAuth.StatusCode)"
    }
  }

  # 3) Hotel search & listing
  $hotelsRes = Invoke-HttpProbe -Url "http://localhost:8082/api/hotels" -TimeoutSec 15
  $firstHotelId = $null
  $hotelCount = 0
  if ($hotelsRes.StatusCode -eq 200) {
    try {
      $hotels = $hotelsRes.Body | ConvertFrom-Json
      $hotelArr = @($hotels)
      $hotelCount = $hotelArr.Count
      if ($hotelCount -gt 0) { $firstHotelId = $hotelArr[0].id }
    } catch {}
  }
  $hotelsDetail = if ($hotelsRes.StatusCode -eq 0) { "HTTP 0 ($($hotelsRes.Error))" } else { "HTTP $($hotelsRes.StatusCode), count=$hotelCount" }
  Add-ApiCheck -Check "Hotel List (/api/hotels)" -Passed ($hotelsRes.StatusCode -eq 200) -Details $hotelsDetail

  $searchRes = Invoke-HttpProbe -Url "http://localhost:8082/api/hotels/search?includeExternal=false" -TimeoutSec 15
  $searchDetail = if ($searchRes.StatusCode -eq 0) { "HTTP 0 ($($searchRes.Error))" } else { "HTTP $($searchRes.StatusCode)" }
  Add-ApiCheck -Check "Hotel Search (/api/hotels/search)" -Passed ($searchRes.StatusCode -eq 200) -Details $searchDetail

  # 4) Room listing & date availability (verifies room-service -> booking-service X-Internal-Service-Key!)
  if ($null -ne $firstHotelId) {
    $roomsRes = Invoke-HttpProbe -Url "http://localhost:8083/api/rooms/hotel/$firstHotelId" -TimeoutSec 15
    $roomsDetail = if ($roomsRes.StatusCode -eq 0) { "HTTP 0 ($($roomsRes.Error))" } else { "HTTP $($roomsRes.StatusCode)" }
    Add-ApiCheck -Check "Rooms by Hotel (/api/rooms/hotel/$firstHotelId)" -Passed ($roomsRes.StatusCode -eq 200) -Details $roomsDetail

    $checkIn = (Get-Date).AddDays(14).ToString("yyyy-MM-dd")
    $checkOut = (Get-Date).AddDays(16).ToString("yyyy-MM-dd")
    $availRes = Invoke-HttpProbe -Url "http://localhost:8083/api/rooms/hotel/$firstHotelId/available?checkIn=$checkIn&checkOut=$checkOut&guests=1" -TimeoutSec 15
    $availCount = 0
    if ($availRes.StatusCode -eq 200) {
      try { $availCount = @($availRes.Body | ConvertFrom-Json).Count } catch {}
    }
    $availDetail = if ($availRes.StatusCode -eq 0) { "HTTP 0 ($($availRes.Error))" } else { "HTTP $($availRes.StatusCode), available=$availCount (internal key handshake verified)" }
    Add-ApiCheck -Check "Room Availability (/available)" -Passed ($availRes.StatusCode -eq 200) -Details $availDetail
  } else {
    Write-Host "  [SKIP] Room availability probe skipped (no approved hotels in DB)." -ForegroundColor Yellow
  }

  # 5) Booking API security & internal key guard
  $bookingUnauth = Invoke-HttpProbe -Url "http://localhost:8084/api/bookings/my" -TimeoutSec 15
  $bookingDetail = if ($bookingUnauth.StatusCode -eq 0) { "HTTP 0 ($($bookingUnauth.Error))" } else { "HTTP $($bookingUnauth.StatusCode) (expected 401 without token)" }
  Add-ApiCheck -Check "Booking Auth Guard (/api/bookings/my)" -Passed ($bookingUnauth.StatusCode -eq 401) -Details $bookingDetail

  $internalProbeUrl = "http://localhost:8084/api/bookings/internal/unavailable-rooms?hotelId=1&checkIn=$((Get-Date).AddDays(14).ToString('yyyy-MM-dd'))&checkOut=$((Get-Date).AddDays(16).ToString('yyyy-MM-dd'))"
  $internalNoKey = Invoke-HttpProbe -Url $internalProbeUrl -TimeoutSec 15
  $internalGuardOk = ($internalNoKey.StatusCode -eq 401 -or $internalNoKey.StatusCode -eq 403)
  $internalDetail = if ($internalNoKey.StatusCode -eq 0) { "HTTP 0 ($($internalNoKey.Error))" } else { "HTTP $($internalNoKey.StatusCode) (expected 401/403 without internal key)" }
  Add-ApiCheck -Check "Booking Internal Key Guard" -Passed $internalGuardOk -Details $internalDetail

  if ($token) {
    $myBookings = Invoke-HttpProbe -Url "http://localhost:8084/api/bookings/my" -Headers @{ Authorization = "Bearer $token" } -TimeoutSec 15
    Add-ApiCheck -Check "Authenticated Bookings (/api/bookings/my)" -Passed ($myBookings.StatusCode -eq 200) -Details "HTTP $($myBookings.StatusCode)"
  }

  $failedApi = @($script:ApiChecks | Where-Object { $_.Status -eq "FAIL" })
  $apiErrLog = Join-Path $logDir "api-verification.startup-error.log"
  if ($failedApi.Count -gt 0) {
    $lines = $failedApi | ForEach-Object { "$($_.Check): $($_.Details)" }
    [void](Write-StartupErrorLog -ServiceId "api-verification" -Reason ($lines -join [Environment]::NewLine) -OutLogPath "" -ErrLogPath "")
  } elseif (Test-Path $apiErrLog) {
    Remove-Item $apiErrLog -Force -ErrorAction SilentlyContinue
  }
}

# ---------------------------------------------------------------------------
# Main Execution (Guarded by Named Mutex to Prevent Simultaneous Runs)
# ---------------------------------------------------------------------------
$mutex = $null
$mutexAcquired = $false
try {
  $createdNew = $false
  $mutex = New-Object System.Threading.Mutex($false, "Local\StayPulseStartupLock", [ref]$createdNew)
  $mutexAcquired = $mutex.WaitOne(0)
  if (-not $mutexAcquired) {
    Write-Host "Another instance of start-staypulse.ps1 is already running. Exiting to prevent duplicate processes." -ForegroundColor Yellow
    exit 1
  }

  Write-Host "=====================================================" -ForegroundColor Cyan
  Write-Host " StayPulse Startup Manager" -ForegroundColor Cyan
  Write-Host " Workspace: $root" -ForegroundColor DarkCyan
  Write-Host "=====================================================" -ForegroundColor Cyan

  if (-not (Test-RuntimePrerequisites)) {
    exit 1
  }

  # Service registry in strict startup dependency order.
  $services = @()

  if ($IncludeCloud) {
    $services += @{
      Id              = "eureka-server"
      Dir             = "Capstone_Project\Backend\eureka-server"
      Port            = 8761
      Command         = ".\mvnw.cmd spring-boot:run"
      HealthUrl       = "http://localhost:8761/"
      HealthSignature = "Eureka"
      MatchToken      = "EurekaServerApplication"
      RequiresEnv     = $false
      RequiredKeys    = @()
      TimeoutSeconds  = $TimeoutSeconds
      Optional        = $true
      EnvMap          = $null
    }
    $services += @{
      Id              = "api-gateway"
      Dir             = "Capstone_Project\Backend\api-gateway"
      Port            = 8080
      Command         = ".\mvnw.cmd spring-boot:run"
      HealthUrl       = "http://localhost:8080/api/test"
      HealthSignature = "StayPulse"
      MatchToken      = "ApiGatewayApplication"
      RequiresEnv     = $false
      RequiredKeys    = @()
      TimeoutSeconds  = $TimeoutSeconds
      Optional        = $true
      EnvMap          = $null
    }
  }

  $services += @(
    @{
      Id              = "auth-service"
      Dir             = "Capstone_Project\Backend\auth-service"
      Port            = 8081
      Command         = ".\mvnw.cmd spring-boot:run"
      HealthUrl       = "http://localhost:8081/api/test"
      HealthSignature = "StayPulse"
      MatchToken      = "AuthServiceApplication"
      RequiresEnv     = $true
      RequiredKeys    = @("DB_PASSWORD", "JWT_SECRET")
      TimeoutSeconds  = $TimeoutSeconds
      Optional        = $false
      EnvMap          = $null
    },
    @{
      Id              = "hotel-service"
      Dir             = "Capstone_Project\Backend\hotel-service"
      Port            = 8082
      Command         = ".\mvnw.cmd spring-boot:run"
      HealthUrl       = "http://localhost:8082/api/hotels/test"
      HealthSignature = '"UP"'
      MatchToken      = "HotelServiceApplication"
      RequiresEnv     = $true
      RequiredKeys    = @("DB_PASSWORD", "JWT_SECRET")
      TimeoutSeconds  = $TimeoutSeconds
      Optional        = $false
      EnvMap          = $null
    },
    @{
      Id              = "room-service"
      Dir             = "Capstone_Project\Backend\room-service"
      Port            = 8083
      Command         = ".\mvnw.cmd spring-boot:run"
      HealthUrl       = "http://localhost:8083/api/rooms/test"
      HealthSignature = '"UP"'
      MatchToken      = "RoomServiceApplication"
      RequiresEnv     = $true
      RequiredKeys    = @("DB_PASSWORD", "JWT_SECRET", "INTERNAL_SERVICE_KEY")
      TimeoutSeconds  = $TimeoutSeconds
      Optional        = $false
      EnvMap          = $null
    },
    @{
      Id              = "booking-service"
      Dir             = "Capstone_Project\Backend\booking-service"
      Port            = 8084
      Command         = ".\mvnw.cmd spring-boot:run"
      HealthUrl       = "http://localhost:8084/api/bookings/test"
      HealthSignature = '"UP"'
      MatchToken      = "BookingServiceApplication"
      RequiresEnv     = $true
      RequiredKeys    = @("DB_PASSWORD", "JWT_SECRET", "INTERNAL_SERVICE_KEY")
      TimeoutSeconds  = $TimeoutSeconds
      Optional        = $false
      EnvMap          = $null
    }
  )

  if ($IncludeExtended) {
    $services += @(
      @{
        Id              = "payment-service"
        Dir             = "Capstone_Project\Backend\payment-service"
        Port            = 8085
        Command         = ".\mvnw.cmd spring-boot:run"
        HealthUrl       = "http://localhost:8085/api/payments/test"
        HealthSignature = ""
        MatchToken      = "PaymentServiceApplication"
        RequiresEnv     = $true
        RequiredKeys    = @("DB_PASSWORD", "JWT_SECRET", "INTERNAL_SERVICE_KEY")
        TimeoutSeconds  = $TimeoutSeconds
        Optional        = $true
        EnvMap          = $null
      },
      @{
        Id              = "review-service"
        Dir             = "Capstone_Project\Backend\review-service"
        Port            = 8086
        Command         = ".\mvnw.cmd spring-boot:run"
        HealthUrl       = "http://localhost:8086/api/reviews/test"
        HealthSignature = ""
        MatchToken      = "ReviewServiceApplication"
        RequiresEnv     = $true
        RequiredKeys    = @("DB_PASSWORD", "JWT_SECRET")
        TimeoutSeconds  = $TimeoutSeconds
        Optional        = $true
        EnvMap          = $null
      },
      @{
        Id              = "notification-service"
        Dir             = "Capstone_Project\Backend\notification-service"
        Port            = 8087
        Command         = ".\mvnw.cmd spring-boot:run"
        HealthUrl       = "http://localhost:8087/api/notifications/test"
        HealthSignature = ""
        MatchToken      = "NotificationServiceApplication"
        RequiresEnv     = $true
        RequiredKeys    = @("DB_PASSWORD", "JWT_SECRET")
        TimeoutSeconds  = $TimeoutSeconds
        Optional        = $true
        EnvMap          = $null
      }
    )
  }

  $frontendService = @{
    Id              = "staypulse-react"
    Dir             = "Capstone_Project\Frontend"
    Port            = 5173
    Command         = "npm.cmd run dev"
    HealthUrl       = "http://localhost:5173/"
    HealthSignature = "staypulse"
    MatchToken      = ""
    RequiresEnv     = $false
    RequiredKeys    = @()
    TimeoutSeconds  = $FrontendTimeoutSeconds
    Optional        = $false
    EnvMap          = $null
  }

  # Phase 1: MySQL readiness
  if (-not (Ensure-MySqlReady)) {
    Write-Host "`nAborting backend startup because MySQL (3306) is not available." -ForegroundColor Red
    exit 1
  }

  # Phase 2: Load & validate environment variables securely
  Write-Host "`n[2/4] Validating environment variables (without printing secrets)..." -ForegroundColor Cyan
  $rootEnv = Read-DotEnvFile -FilePath (Join-Path $root ".env")
  $envErrors = Test-BackendEnvironment -Services $services -RootEnv $rootEnv
  if ($envErrors.Count -gt 0) {
    foreach ($err in $envErrors) {
      Write-Host "  ERROR: $err" -ForegroundColor Red
    }
    $errPath = Write-StartupErrorLog -ServiceId "env-validation" -Reason ($envErrors -join [Environment]::NewLine) -OutLogPath "" -ErrLogPath ""
    Write-Host "  Saved details to: logs\$(Split-Path $errPath -Leaf)" -ForegroundColor Yellow
    exit 1
  }
  Write-Host "  Environment validation -> OK (DB_PASSWORD, JWT_SECRET, INTERNAL_SERVICE_KEY verified & consistent)" -ForegroundColor Green

  # Phase 3: Start backend services sequentially, then React frontend
  Write-Host "`n[3/4] Starting and health-checking services in order..." -ForegroundColor Cyan
  foreach ($svc in $services) {
    [void](Start-ManagedService -Service $svc)
  }
  [void](Start-ManagedService -Service $frontendService)

  # Phase 4: Verify live APIs
  $coreBackendsHealthy = (
    ($script:Results | Where-Object { $_.Port -in @(8081, 8082, 8083, 8084) -and $_.Status -in @("RUNNING", "ALREADY RUNNING") }).Count -eq 4
  )
  if (-not $SkipApiVerification -and $coreBackendsHealthy) {
    Invoke-ApiVerification
  } elseif (-not $SkipApiVerification) {
    Write-Host "`n[4/4] Skipping API verification because one or more core backend services failed to start." -ForegroundColor Yellow
  }

  # Summary table
  Write-Host "`n==================== StayPulse Status Summary ====================" -ForegroundColor Cyan
  $script:Results | Format-Table -Property Service, Port, Status, PID, Details -AutoSize
  Write-Host "Logs directory: $logDir" -ForegroundColor DarkCyan

  if ($script:HasFatalFailure) {
    Write-Host "RESULT: One or more required services or checks FAILED. Inspect logs\*.startup-error.log." -ForegroundColor Red
    exit 1
  } else {
    Write-Host "RESULT: All StayPulse core services are healthy! Open http://localhost:5173" -ForegroundColor Green
    exit 0
  }
} finally {
  if ($mutexAcquired -and $null -ne $mutex) {
    try { $mutex.ReleaseMutex() } catch {}
  }
  if ($null -ne $mutex) {
    $mutex.Dispose()
  }
}

