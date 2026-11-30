param([Parameter(Mandatory = $true)][string]$Saida)

$ErrorActionPreference = 'Stop'
$framework = Join-Path $env:WINDIR 'Microsoft.NET/Framework64/v4.0.30319'
if (-not (Test-Path (Join-Path $framework 'csc.exe'))) {
    $framework = Join-Path $env:WINDIR 'Microsoft.NET/Framework/v4.0.30319'
}
$compilador = Join-Path $framework 'csc.exe'
if (-not (Test-Path $compilador)) {
    throw 'O compilador do .NET Framework 4 precisa estar disponível.'
}
$programa = Join-Path $Saida 'windows/AcessibilidadeWindows.exe'
$fonte = Join-Path $PSScriptRoot 'AcessibilidadeWindows.cs'
$fala = Join-Path $PSScriptRoot 'FalaLeitorWindows.cs'
New-Item -ItemType Directory -Force (Split-Path $programa) | Out-Null
$intermediario = Join-Path (Split-Path ([IO.Path]::GetFullPath($Saida)) -Parent) 'uia-interop'
New-Item -ItemType Directory -Force $intermediario | Out-Null
$interop = Join-Path $intermediario 'NativeUIA.Interop.dll'
$windowsPowerShell = Join-Path $env:WINDIR 'System32/WindowsPowerShell/v1.0/powershell.exe'
& $windowsPowerShell -NoProfile -NonInteractive -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot 'ImportarUIA.ps1') $interop
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$nativo = Join-Path $PSScriptRoot 'UiaNativa.cs'
$opcoes = @("/link:$interop", '/nologo', '/optimize+', '/target:exe', "/out:$programa",
    "/reference:$framework/WPF/WindowsBase.dll",
    "/reference:$framework/WPF/UIAutomationClient.dll",
    "/reference:$framework/WPF/UIAutomationTypes.dll",
    '/reference:System.Windows.Forms.dll', '/reference:Accessibility.dll', $fonte, $fala, $nativo)
& $compilador @opcoes
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
