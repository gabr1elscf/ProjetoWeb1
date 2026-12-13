$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    & "$PSScriptRoot/test.ps1"
    if (-not $?) { throw 'O pacote exige todos os testes aprovados.' }
    & jar --create --file build/academia.jar --main-class br.com.academia.Main -C build/classes .
    if ($LASTEXITCODE -ne 0) { throw 'Falha na criação do JAR.' }
    Write-Output "Pacote criado: $PSScriptRoot/build/academia.jar"
} finally { Pop-Location }
