$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $classes = Join-Path $PSScriptRoot 'build/classes'
    if (Test-Path -LiteralPath $classes) {
        $resolved = (Resolve-Path -LiteralPath $classes).Path
        if ($resolved -ne [IO.Path]::GetFullPath($classes)) { throw 'Pasta de classes inesperada.' }
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
    New-Item -ItemType Directory -Force $classes | Out-Null
    $sources = @(Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
    if ($sources.Count -eq 0) { throw 'Nenhum fonte Java encontrado.' }
    & javac -encoding UTF-8 --release 17 -d $classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação.' }
} finally { Pop-Location }
