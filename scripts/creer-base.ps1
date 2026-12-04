<#
 Creates the MySQL database and a dedicated application user (not root).
 Root is used once, with a masked prompt; nothing is stored on disk.
 Usage:  .\scripts\creer-base.ps1
#>
param(
    [string]$NomBase = 'profils',
    [string]$UtilisateurApp = 'profils_app',
    [string]$HoteMysql = 'localhost'
)
$ErrorActionPreference = 'Stop'

function Lire-Secret([string]$invite) {
    $s = Read-Host -Prompt $invite -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($s)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}

if ($NomBase -notmatch '^[A-Za-z0-9_]+$' -or $UtilisateurApp -notmatch '^[A-Za-z0-9_]+$') {
    throw 'Database and user names may only contain letters, digits and underscores.'
}

$mdpRoot = Lire-Secret 'Mot de passe root MySQL'
$mdpApp = Lire-Secret "Mot de passe a donner a $UtilisateurApp (12 caracteres minimum)"
if ($mdpApp.Length -lt 12) { throw 'Mot de passe trop court (12 caracteres minimum).' }
if ($mdpApp.Contains("'") -or $mdpApp.Contains('\')) { throw "Evitez les caracteres ' et \ dans ce mot de passe." }

# The SQL goes through a temporary file that is deleted at once; it holds the app password.
$fichier = New-TemporaryFile
try {
    @"
CREATE DATABASE IF NOT EXISTS ``$NomBase`` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS '$UtilisateurApp'@'localhost' IDENTIFIED BY '$mdpApp';
ALTER USER '$UtilisateurApp'@'localhost' IDENTIFIED BY '$mdpApp';
GRANT ALL PRIVILEGES ON ``$NomBase``.* TO '$UtilisateurApp'@'localhost';
FLUSH PRIVILEGES;
"@ | Set-Content -Path $fichier -Encoding ascii

    $env:MYSQL_PWD = $mdpRoot
    $chemin = $fichier.FullName -replace '\\', '/'
    & mysql -h $HoteMysql -u root -e "source $chemin"
    if ($LASTEXITCODE -ne 0) { throw 'MySQL a refuse la commande (voir le message ci-dessus).' }
}
finally {
    Remove-Item $fichier -Force -ErrorAction SilentlyContinue
    Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
}
Write-Host "Base '$NomBase' et utilisateur '$UtilisateurApp' prets." -ForegroundColor Green
