$ErrorActionPreference = "Stop"
Set-Location "$PSScriptRoot\frontend"
Write-Host "Starting Invoice Management System Frontend on http://localhost:4200..." -ForegroundColor Cyan
npm start
