$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    New-Item -ItemType Directory -Force build/classes | Out-Null
    $sources = @(Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
    if ($sources.Count -eq 0) { throw 'Nenhum fonte Java encontrado.' }
    & javac -encoding UTF-8 --release 17 -d build/classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação.' }
} finally { Pop-Location }
