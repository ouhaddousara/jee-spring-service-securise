<#
 Starts the API on port 8082. Secrets are asked with a masked prompt and live only in this
 PowerShell process (environment variables), never in a file.
 Usage:  .\scripts\lancer-backend.ps1            (dev profile: GraphQL introspection on)
         .\scripts\lancer-backend.ps1 -Profil prod
#>
param(
    [ValidateSet('dev', 'prod')][string]$Profil = 'dev',
    [string]$UtilisateurBase = 'profils_app',
    [string]$NomBase = 'profils'
)
$ErrorActionPreference = 'Stop'

function Lire-Secret([string]$invite) {
    $s = Read-Host -Prompt $invite -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($s)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}

$env:DB_NAME = $NomBase
$env:DB_USER = $UtilisateurBase
$env:DB_PASSWORD = Lire-Secret "Mot de passe MySQL de $UtilisateurBase"

# JWT signing key: random, regenerated at each start (tokens then do not survive a restart).
$octets = New-Object byte[] 48
[Security.Cryptography.RandomNumberGenerator]::Fill($octets)
$env:JWT_SECRET = [Convert]::ToBase64String($octets)

# Demo accounts are created only for the passwords you provide (empty = account not created).
foreach ($cle in 'ADMIN', 'GESTIONNAIRE', 'LECTEUR') {
    $mdp = Lire-Secret "Mot de passe du compte $($cle.ToLower()) (12+ caracteres, vide = ne pas creer)"
    if ($mdp -ne '' -and $mdp.Length -lt 12) { throw "Le mot de passe de $cle doit avoir 12 caracteres minimum." }
    Set-Item -Path "Env:APP_$($cle)_PASSWORD" -Value $mdp
}

Push-Location (Join-Path $PSScriptRoot '..\backend')
try {
    & mvn -q "-Dspring-boot.run.profiles=$Profil" spring-boot:run
}
finally {
    Pop-Location
    foreach ($n in 'DB_PASSWORD', 'JWT_SECRET', 'APP_ADMIN_PASSWORD', 'APP_GESTIONNAIRE_PASSWORD', 'APP_LECTEUR_PASSWORD') {
        Remove-Item "Env:\$n" -ErrorAction SilentlyContinue
    }
}
