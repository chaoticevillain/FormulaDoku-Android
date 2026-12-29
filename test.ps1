# Run verification on a Windows machine with JDK 21. No external test dependencies.
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $out = 'build/test'
    New-Item -ItemType Directory -Force -Path $out | Out-Null
    $src = (Get-ChildItem -LiteralPath 'shared/src','tests/src' -File -Recurse -Filter '*.java').FullName
    javac -encoding UTF-8 --release 21 -d $out @src
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    function Test-FormulaDokuClass([string] $Name) {
        java '-Djava.awt.headless=true' -cp $out "formuladoku.$Name" @args
        if ($LASTEXITCODE -ne 0) { throw "$Name failed" }
    }
    Test-FormulaDokuClass FormulasTest
    Test-FormulaDokuClass PuzzleTest 5000
    Test-FormulaDokuClass GameTest 1000
    Write-Host 'All game logic tests passed.'
} finally {
    Pop-Location
}
