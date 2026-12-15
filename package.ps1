$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    & "$PSScriptRoot/test.ps1"
    if (-not $?) { throw 'O pacote exige todos os testes aprovados.' }
    & jar --create --file build/estoque.jar --main-class br.com.estoque.Main -C build/classes .
    if ($LASTEXITCODE -ne 0) { throw 'Falha na criação do JAR.' }
    Write-Output "Pacote criado: $PSScriptRoot/build/estoque.jar"
} finally { Pop-Location }
