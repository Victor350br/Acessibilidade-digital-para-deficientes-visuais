@echo off
setlocal
set "CLASSE=com.mycompany.digital_acess_project.Digital_acess_project"
if /I "%~1"=="--verificar-banco" set "CLASSE=com.mycompany.digital_acess_project.database.ConnectionCheck"

set "JDK21="
if defined JAVA_HOME call :selecionar_jdk "%JAVA_HOME%"
if not defined JDK21 call :selecionar_jdk "%LOCALAPPDATA%\AcessibilidadeDigital\jdk21"
if not defined JDK21 for /f "delims=" %%I in ('where.exe java.exe 2^>nul') do call :selecionar_jdk "%%~dpI.."
if not defined JDK21 (
    echo JDK 21 nao encontrado. Instale o JDK 21 e configure JAVA_HOME. Veja o README.
    goto falha
)
set "JAVA_HOME=%JDK21%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

if /I "%~1" neq "--sem-iniciar-banco" if not defined DB_URL (
    call "%~dp0Iniciar-banco.cmd" --sem-pausa
    if errorlevel 1 echo O PostgreSQL local esta indisponivel.
)

pushd "%~dp0digital_acess_project" || goto falha
echo Compilando com JDK 21...
call mvnw.cmd compile exec:exec "-Dexec.mainClass=%CLASSE%"
set "RESULTADO=%ERRORLEVEL%"
popd
if not "%RESULTADO%"=="0" goto falha
exit /b 0

:selecionar_jdk
if defined JDK21 exit /b 0
if not exist "%~1\bin\javac.exe" exit /b 0
if not exist "%~1\release" exit /b 0
findstr.exe /R /B /C:"JAVA_VERSION=.21[^0-9]" "%~1\release" >nul
if not errorlevel 1 for %%J in ("%~1") do set "JDK21=%%~fJ"
exit /b 0

:falha
echo Nao foi possivel concluir. Veja a mensagem acima e a secao de solucao de problemas no README.
if "%~1"=="" pause
exit /b 1
