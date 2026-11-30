@echo off
setlocal
set "BIN=%ProgramFiles%\PostgreSQL\17\bin"
if defined PG_BIN set "BIN=%PG_BIN%"
set "DADOS=%LOCALAPPDATA%\AcessibilidadeDigital\postgresql-17\data"
set "LOG=%LOCALAPPDATA%\AcessibilidadeDigital\postgresql-17\postgres.log"
set "TAREFA=AcessibilidadeDigital-PostgreSQL5434"

if not exist "%BIN%\pg_isready.exe" (
    echo PostgreSQL 17 nao encontrado. Consulte a secao de instalacao no README.
    goto falha
)
"%BIN%\pg_isready.exe" -q -h 127.0.0.1 -p 5434
if not errorlevel 1 goto pronto

if not exist "%DADOS%\PG_VERSION" (
    echo O banco local ainda nao foi preparado. Consulte a secao "Primeira configuracao" no README.
    goto falha
)
echo Iniciando o PostgreSQL local na porta 5434...
schtasks.exe /Run /TN "%TAREFA%" >nul 2>&1
if errorlevel 1 (
    "%BIN%\pg_ctl.exe" -D "%DADOS%" -l "%LOG%" -w -t 15 start
    if errorlevel 1 goto falha
)
for /L %%I in (1,1,15) do (
    "%BIN%\pg_isready.exe" -q -h 127.0.0.1 -p 5434
    if not errorlevel 1 goto pronto
    ping.exe -n 2 127.0.0.1 >nul
)
echo A porta 5434 nao respondeu. Veja o log em "%LOG%".
goto falha

:pronto
echo PostgreSQL pronto em localhost:5434.
if /I not "%~1"=="--sem-pausa" pause
exit /b 0

:falha
if /I not "%~1"=="--sem-pausa" pause
exit /b 1
