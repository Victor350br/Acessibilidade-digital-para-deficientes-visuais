param(
    [ValidateSet('Testes', 'Aplicacao')][string]$Modo = 'Testes',
    [int]$Porta = 55434
)

$ErrorActionPreference = 'Stop'
$postgres = 'C:\Program Files\PostgreSQL\17\bin'
$initdb = Join-Path $postgres 'initdb.exe'
$pgctl = Join-Path $postgres 'pg_ctl.exe'
$createdb = Join-Path $postgres 'createdb.exe'
$psql = Join-Path $postgres 'psql.exe'
foreach ($programa in @($initdb, $pgctl, $createdb, $psql)) {
    if (-not (Test-Path -LiteralPath $programa)) { throw "PostgreSQL 17 não encontrado: $programa" }
}

$raiz = Join-Path ([IO.Path]::GetTempPath()) ("acessibilidade-teste-" + [guid]::NewGuid().ToString('N'))
$dados = Join-Path $raiz 'dados'
$projeto = Join-Path (Split-Path $PSScriptRoot -Parent) 'digital_acess_project'
$schema = Join-Path (Split-Path $PSScriptRoot -Parent) 'database\schema.sql'
$banco = 'acessibilidade_teste_' + [guid]::NewGuid().ToString('N').Substring(0, 10)
$iniciado = $false
$ambienteOriginal = @{}
foreach ($variavel in @('DB_URL','DB_USER','DB_PASSWORD','JAVA_HOME','PATH')) {
    $ambienteOriginal[$variavel] = [Environment]::GetEnvironmentVariable($variavel, 'Process')
}
try {
    New-Item -ItemType Directory -Path $raiz | Out-Null
    & $initdb -D $dados -U app_acessibilidade -A trust -E UTF8 --locale=C --no-instructions
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar o cluster de teste.' }
    & $pgctl -D $dados -o "-h 127.0.0.1 -p $Porta" -w start
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao iniciar o cluster de teste.' }
    $iniciado = $true
    & $createdb -w -h 127.0.0.1 -p $Porta -U app_acessibilidade $banco
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar a base descartável.' }
    & $psql -w -v ON_ERROR_STOP=1 -h 127.0.0.1 -p $Porta -U app_acessibilidade -d $banco -f $schema
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao instalar o esquema da base descartável.' }

    $env:DB_URL = "jdbc:postgresql://127.0.0.1:$Porta/$banco"
    $env:DB_USER = 'app_acessibilidade'
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    $candidatosJdk = @($env:JAVA_HOME, (Join-Path $env:LOCALAPPDATA 'AcessibilidadeDigital\jdk21'))
    $candidatosJdk += @(Get-Command java.exe -All -ErrorAction SilentlyContinue | ForEach-Object {
        Split-Path (Split-Path $_.Source -Parent) -Parent
    })
    $jdkTeste = $candidatosJdk | Where-Object {
        $_ -and (Test-Path -LiteralPath (Join-Path $_ 'bin\javac.exe')) -and
        (Test-Path -LiteralPath (Join-Path $_ 'release')) -and
        (Select-String -LiteralPath (Join-Path $_ 'release') -Pattern '^JAVA_VERSION="21(?:\.|"|-)')
    } | Select-Object -First 1
    if (-not $jdkTeste) { throw 'Configure JAVA_HOME ou PATH com um JDK 21 antes de executar os testes.' }
    $env:JAVA_HOME = $jdkTeste
    $env:PATH = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:PATH
    Push-Location $projeto
    try {
        if ($Modo -eq 'Testes') {
            & .\mvnw.cmd '-Dteste.postgres=true' clean verify
        } else {
            & .\mvnw.cmd compile exec:exec
        }
        if ($LASTEXITCODE -ne 0) { throw "Maven terminou com código $LASTEXITCODE." }
    } finally { Pop-Location }
} finally {
    foreach ($variavel in $ambienteOriginal.Keys) {
        [Environment]::SetEnvironmentVariable($variavel, $ambienteOriginal[$variavel], 'Process')
    }
    if ($iniciado) {
        & $pgctl -D $dados -m fast -w stop | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Não foi possível parar o cluster descartável em $dados." }
    }
    $temp = [IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\') + '\'
    $alvo = [IO.Path]::GetFullPath($raiz)
    if ($alvo.StartsWith($temp, [StringComparison]::OrdinalIgnoreCase) -and
            (Split-Path $alvo -Leaf) -like 'acessibilidade-teste-*') {
        Remove-Item -LiteralPath $alvo -Recurse -Force -ErrorAction SilentlyContinue
    }
}
