param(
    [string]$Dados = 'dados',
    [string]$Relatorios = 'relatorios'
)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    & "$PSScriptRoot/build.ps1"
    if (-not $?) { throw 'Falha ao preparar a aplicação.' }
    & java '-Dfile.encoding=UTF-8' -cp build/classes br.com.estoque.Main $Dados $Relatorios
    if ($LASTEXITCODE -ne 0) { throw 'A aplicação terminou com erro.' }
} finally { Pop-Location }
