$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    & "$PSScriptRoot/build.ps1"
    if (-not $?) { throw 'Falha na compilação principal.' }
    New-Item -ItemType Directory -Force build/test-classes | Out-Null
    $sources = @(Get-ChildItem src/test/java -Recurse -Filter *.java | ForEach-Object FullName)
    & javac -encoding UTF-8 --release 17 -cp build/classes -d build/test-classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'Falha na compilação dos testes.' }
    $classpath = "build/classes$([IO.Path]::PathSeparator)build/test-classes"
    foreach ($teste in @('TesteEstoque', 'TestePersistencia', 'TesteRelatorios', 'TesteConsole')) {
        & java '-Dfile.encoding=UTF-8' -cp $classpath "br.com.estoque.$teste"
        if ($LASTEXITCODE -ne 0) { throw "Falhou: $teste" }
    }
    Write-Output 'Todos os testes passaram.'
} finally { Pop-Location }
