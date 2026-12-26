param(
    [ValidateSet("dev", "h2")]
    [string]$Profile = "dev"
)

$ErrorActionPreference = "Stop"
Set-Location "$PSScriptRoot\backend"

if ($env:JAVA_HOME) {
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
}

$env:SPRING_PROFILES_ACTIVE = $Profile
Write-Host "Starting Invoice Management System Backend (profile: $Profile)..." -ForegroundColor Cyan
mvn spring-boot:run
