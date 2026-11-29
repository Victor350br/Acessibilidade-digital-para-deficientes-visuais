#!/usr/bin/env bash
set -euo pipefail
RAIZ=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
# shellcheck source=../Iniciar.sh
source "$RAIZ/Iniciar.sh"
modo=testes
porta=${PG_TEST_PORT:-55434}
while [[ $# -gt 0 ]]; do
    case "$1" in
        --aplicacao) modo=aplicacao; shift ;;
        --testes) modo=testes; shift ;;
        --porta) [[ $# -ge 2 ]] || { echo 'Falta valor para --porta.' >&2; exit 2; }; porta=$2; shift 2 ;;
        --help|-h) echo 'Uso: bash scripts/banco-descartavel.sh [--testes | --aplicacao] [--porta 55434]'; exit 0 ;;
        *) echo "Opção desconhecida: $1" >&2; exit 2 ;;
    esac
done
[[ "$porta" =~ ^[0-9]{4,5}$ ]] && (( 10#$porta >= 1024 && 10#$porta <= 65535 )) || { echo 'Porta inválida (1024 a 65535).' >&2; exit 2; }
[[ $(id -u) -ne 0 ]] || { echo 'Execute como usuário comum: initdb não aceita root.' >&2; exit 1; }
preparar_maven
if [[ -z "${PG_BIN:-}" ]]; then
    while IFS= read -r candidato; do
        if [[ -x "$candidato/initdb" && -x "$candidato/pg_ctl" ]]; then PG_BIN=$candidato; break; fi
    done < <(printf '%s\n' /usr/lib/postgresql/*/bin | sort -Vr)
fi
if [[ -z "${PG_BIN:-}" ]] && command -v initdb >/dev/null; then PG_BIN=$(dirname -- "$(command -v initdb)"); fi
for programa in initdb pg_ctl createdb psql; do
    [[ -x "${PG_BIN:-}/$programa" ]] || { echo 'PostgreSQL não encontrado. Instale o servidor 17+ ou configure PG_BIN.' >&2; exit 1; }
done
versao=$("$PG_BIN/initdb" --version | sed -E 's/.* ([0-9]+)(\..*)?$/\1/')
[[ "$versao" =~ ^[0-9]+$ ]] && (( versao >= 17 )) || { echo 'Use PostgreSQL 17 ou posterior.' >&2; exit 1; }
if [[ "$modo" == testes && -z "${DISPLAY:-}" ]]; then
    command -v xvfb-run >/dev/null || { echo 'Instale xvfb para testes sem DISPLAY.' >&2; exit 1; }
fi
if [[ "$modo" == aplicacao && -z "${DISPLAY:-}" ]]; then echo '--aplicacao requer uma sessão gráfica.' >&2; exit 1; fi

temporario=$(mktemp -d /tmp/acessibilidade-teste.XXXXXXXXXX)
dados="$temporario/dados"
limpar() {
    local status=$?
    trap - EXIT INT TERM
    # Mesmo uma inicialização interrompida pode deixar o servidor ativo.
    if [[ -f "$dados/postmaster.pid" ]]; then
        if ! "$PG_BIN/pg_ctl" -D "$dados" -m fast -w stop; then
            echo "Não foi possível parar PostgreSQL. Arquivos preservados em $temporario" >&2
            exit 1
        fi
    fi
    if [[ ! -L "$temporario" && "$(realpath -e -- "$temporario")" == "$temporario" &&
        "$temporario" =~ ^/tmp/acessibilidade-teste\.[A-Za-z0-9]{10}$ ]]; then
        rm -rf -- "$temporario"
    else
        echo "Caminho temporário inesperado; remoção recusada: $temporario" >&2
        exit 1
    fi
    exit "$status"
}
trap limpar EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
"$PG_BIN/initdb" -D "$dados" -U app_acessibilidade -A trust -E UTF8 --locale=C --no-instructions
"$PG_BIN/pg_ctl" -D "$dados" -l "$temporario/postgres.log" -o "-h 127.0.0.1 -p $porta -k $temporario" -w start
banco="acessibilidade_teste_$(date +%s)_$$"
"$PG_BIN/createdb" -w -h 127.0.0.1 -p "$porta" -U app_acessibilidade "$banco"
"$PG_BIN/psql" -w -h 127.0.0.1 -p "$porta" -U app_acessibilidade -d "$banco" -v ON_ERROR_STOP=1 -f "$RAIZ/database/schema.sql"
export DB_URL="jdbc:postgresql://127.0.0.1:$porta/$banco"
export DB_USER=app_acessibilidade
export DB_PASSWORD=''
if [[ "$modo" == aplicacao ]]; then
    bash "$RAIZ/Iniciar.sh"
else
    cd -- "$RAIZ/digital_acess_project"
    if [[ -z "${DISPLAY:-}" ]]; then
        xvfb-run -a sh ./mvnw -Dteste.postgres=true clean verify
    else
        sh ./mvnw -Dteste.postgres=true clean verify
    fi
fi
