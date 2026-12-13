param([string]$Arquivo = 'dados/academia.dat')
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    & "$PSScriptRoot/build.ps1"
    & java '-Dfile.encoding=UTF-8' -cp build/classes br.com.academia.Main $Arquivo
    if ($LASTEXITCODE -ne 0) { throw 'A aplicação terminou com erro.' }
} finally { Pop-Location }
