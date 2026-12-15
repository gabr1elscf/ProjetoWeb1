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
    $testes = @(Get-ChildItem src/test/java/br/com/estoque -Filter 'Teste*.java' |
        Where-Object { Select-String -LiteralPath $_.FullName -Pattern 'public static void main' -Quiet } |
        Sort-Object Name | ForEach-Object BaseName)
    if ($testes.Count -eq 0) { throw 'Nenhum teste executável foi encontrado.' }
    foreach ($teste in $testes) {
        & java '-Dfile.encoding=UTF-8' -cp $classpath "br.com.estoque.$teste"
        if ($LASTEXITCODE -ne 0) { throw "Falhou: $teste" }
    }
    Write-Output 'Todos os testes passaram.'
} finally { Pop-Location }
