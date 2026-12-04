<# Starts Angular on http://localhost:4200 (installs dependencies on first run). #>
$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '..\frontend')
try {
    if (-not (Test-Path 'node_modules')) { npm ci }
    npx ng serve --port 4200
}
finally { Pop-Location }
