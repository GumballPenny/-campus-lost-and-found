$ErrorActionPreference='Stop'
Set-Location (Split-Path -Parent $PSScriptRoot)
if (-not $env:DB_USERNAME) {
    $dbUser=Read-Host 'PostgreSQL username (Enter = postgres)'
    $env:DB_USERNAME=if ($dbUser) { $dbUser } else { 'postgres' }
}
if (-not $env:DB_PASSWORD) {
    $secure=Read-Host 'PostgreSQL password (input is hidden)' -AsSecureString
    $env:DB_PASSWORD=[System.Net.NetworkCredential]::new('', $secure).Password
}
if (-not $env:DB_URL) { $env:DB_URL='jdbc:postgresql://localhost:5432/css' }
if (-not $env:CSS_JWT_SECRET) {
    $env:CSS_JWT_SECRET=[guid]::NewGuid().ToString('N')+[guid]::NewGuid().ToString('N')
}
if (-not $env:CSS_DEV_PASSWORD) {
    $devPassword=Read-Host 'Password for local finder and custodian (input is hidden)' -AsSecureString
    $env:CSS_DEV_PASSWORD=[System.Net.NetworkCredential]::new('', $devPassword).Password
}
$env:SPRING_PROFILES_ACTIVE='dev'
Write-Output 'Open http://localhost:8080/ when Started Application appears. Ctrl+C stops it.'
& "$PSScriptRoot/maven.ps1" '-DskipTests' 'package' 'spring-boot:run'
