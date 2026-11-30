#!/usr/bin/env bash
set -euo pipefail

RAIZ_ASSISTENTE=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)

classificar_sessao() {
    if [[ "${XDG_SESSION_TYPE:-}" == x11 && -n "${DISPLAY:-}" ]]; then echo x11
    elif [[ -n "${WSL_DISTRO_NAME:-}" && -n "${WAYLAND_DISPLAY:-}" ]]; then echo wslg
    elif [[ "${XDG_SESSION_TYPE:-}" == wayland || -n "${WAYLAND_DISPLAY:-}" ]]; then echo wayland
    elif [[ -n "${DISPLAY:-}" ]]; then echo x11
    else echo sem-display; fi
}

preparar_sessao() {
    export ACESSIBILIDADE_SESSAO=$(classificar_sessao)
    if [[ "$ACESSIBILIDADE_SESSAO" == x11 ]]; then export GDK_BACKEND=x11; fi
}

preparar_audio() {
    [[ -z "${ALSA_CONFIG_PATH:-}" ]] || return 0
    if [[ -n "${ACESSIBILIDADE_ALSA_CONFIG:-}" ]]; then
        [[ -f "$ACESSIBILIDADE_ALSA_CONFIG" ]] || { echo 'Arquivo ACESSIBILIDADE_ALSA_CONFIG não encontrado.' >&2; return 1; }
        export ALSA_CONFIG_PATH="$ACESSIBILIDADE_ALSA_CONFIG"
    elif [[ "$(classificar_sessao)" == wslg ]] && command -v pactl >/dev/null && pactl info >/dev/null 2>&1; then
        if compgen -G '/usr/lib/*/alsa-lib/libasound_module_pcm_pulse.so' >/dev/null; then
            export ALSA_CONFIG_PATH="$RAIZ_ASSISTENTE/scripts/alsa-pulse.conf"
        else
            echo 'Áudio WSLg: instale libasound2-plugins para disponibilizar a saída ao Java.' >&2
        fi
    fi
}

preparar_java() {
    local candidato executavel
    local -a candidatos=("${JAVA_HOME:-}")
    executavel=$(command -v javac || true)
    if [[ -n "$executavel" ]]; then
        candidatos+=("$(dirname -- "$(dirname -- "$(readlink -f -- "$executavel")")")")
    fi
    for candidato in "${candidatos[@]}"; do
        [[ -n "$candidato" ]] || continue
        [[ -x "$candidato/bin/java" && -x "$candidato/bin/javac" ]] || continue
        if "$candidato/bin/javac" -version 2>&1 | grep -Eq '^javac 21([. -]|$)' &&
            "$candidato/bin/java" -version 2>&1 | head -n 1 | grep -Eq 'version "21([. -]|\")'; then
            export JAVA_HOME="$candidato"
            export PATH="$JAVA_HOME/bin:$PATH"
            return
        fi
    done
    echo 'JDK 21 não encontrado. Configure JAVA_HOME ou javac no PATH.' >&2
    return 1
}

preparar_maven() {
    # O wrapper usa unzip; a alternativa tar não extrai a distribuição ZIP com segurança.
    command -v unzip >/dev/null || { echo 'Instale unzip antes de executar o Maven Wrapper.' >&2; return 1; }
    preparar_java
}

diagnostico_linux() {
    preparar_sessao
    preparar_audio
    printf 'Sessão: %s; DISPLAY=%s; WAYLAND_DISPLAY=%s\n' "${XDG_SESSION_TYPE:-não informada}" "${DISPLAY:-ausente}" "${WAYLAND_DISPLAY:-ausente}"
    if preparar_java; then printf 'JDK 21: %s\n' "$JAVA_HOME"; fi
    if command -v unzip >/dev/null; then echo 'Maven: unzip disponível'; else echo 'Maven: unzip ausente'; fi
    if [[ "$ACESSIBILIDADE_SESSAO" == wslg ]]; then
        echo 'WSLg: aplicações Linux integradas ao Windows; assistência global ao desktop Windows indisponível. Use Iniciar.cmd no Windows.'
    elif [[ "$ACESSIBILIDADE_SESSAO" == wayland ]]; then
        echo 'WAYLAND: suporte parcial. Mouse, bordas e atalho globais de aplicativos Wayland nativos NÃO são suportados. XWayland não amplia essa cobertura.'
    elif [[ -z "${DISPLAY:-}" ]]; then
        echo 'SEM DISPLAY: a interface e os recursos globais precisam de uma sessão gráfica.'
    else
        echo 'X11: recursos globais dependem das bibliotecas e permissões abaixo; requerem teste no desktop.'
    fi
    if [[ -x /usr/bin/python3 ]]; then
        /usr/bin/python3 - <<'PY'
import ctypes
for name in ('libX11.so.6', 'libXi.so.6', 'libXtst.so.6', 'libXext.so.6', 'libXrandr.so.2',
             'libxkbfile.so.1', 'libxkbcommon-x11.so.0', 'libxkbcommon.so.0', 'libX11-xcb.so.1',
             'libxcb.so.1', 'libXinerama.so.1', 'libXt.so.6', 'libxcb-xkb.so.1', 'libasound.so.2'):
    try:
        ctypes.CDLL(name)
        print('Biblioteca: ' + name + ' disponível')
    except OSError as e:
        print('Biblioteca: ' + name + ' AUSENTE: ' + str(e))
try:
    import gi
    gi.require_version('Atspi', '2.0')
    from gi.repository import Atspi
    print('AT-SPI: disponível; desktops=' + str(Atspi.get_desktop_count()) + ' (não comprova cobertura de aplicativos)')
except Exception as e:
    print('AT-SPI: indisponível: ' + str(e))
try:
    import gi
    gi.require_version('Gdk', '3.0')
    from gi.repository import Gdk
    display = Gdk.Display.get_default()
    print('Gdk 3: ' + (display.get_name() if display else 'sem conexão gráfica'))
except Exception as e:
    print('Gdk 3: indisponível: ' + str(e))
try:
    x11 = ctypes.CDLL('libX11.so.6')
    x11.XOpenDisplay.argtypes = [ctypes.c_char_p]
    x11.XOpenDisplay.restype = ctypes.c_void_p
    x11.XCloseDisplay.argtypes = [ctypes.c_void_p]
    x11.XQueryExtension.argtypes = [ctypes.c_void_p, ctypes.c_char_p, ctypes.POINTER(ctypes.c_int), ctypes.POINTER(ctypes.c_int), ctypes.POINTER(ctypes.c_int)]
    d = x11.XOpenDisplay(None)
    if d:
        a, b, c = ctypes.c_int(), ctypes.c_int(), ctypes.c_int()
        available = x11.XQueryExtension(d, b'XInputExtension', ctypes.byref(a), ctypes.byref(b), ctypes.byref(c))
        print('XInput: ' + ('extensão disponível (XI2 requer teste de eventos)' if available else 'extensão ausente'))
        x11.XCloseDisplay(d)
    else:
        print('XInput: sem conexão X11')
except Exception as e:
    print('XInput: indisponível: ' + str(e))
PY
    else
        echo '/usr/bin/python3 ausente: instale Python 3, PyGObject, AT-SPI e Gdk 3.'
    fi
    if command -v pactl >/dev/null && command -v parec >/dev/null && pactl info >/dev/null 2>&1; then
        echo 'PulseAudio/PipeWire-Pulse: servidor acessível; fontes de captura:'
        pactl list short sources || true
        echo 'Streams de reprodução atuais (a presença não comprova classificação da fala):'
        pactl list short sink-inputs || true
    else
        echo 'Fala do leitor: pactl/parec ausentes ou servidor PulseAudio/PipeWire-Pulse inacessível; prioridade automática não disponível.'
    fi
    printf 'ALSA_CONFIG_PATH=%s\n' "${ALSA_CONFIG_PATH:-padrão do sistema}"
}

iniciar_linux() {
    local modo=${1:-}
    case "$modo" in
        --diagnostico) diagnostico_linux; return ;;
        --help|-h) echo 'Uso: bash Iniciar.sh [--diagnostico | --testes | --banco-descartavel]'; return ;;
        ''|--testes|--banco-descartavel) ;;
        *) echo "Opção desconhecida: $modo" >&2; return 2 ;;
    esac
    [[ $# -le 1 ]] || { echo 'Passe apenas uma opção.' >&2; return 2; }
    preparar_maven
    preparar_sessao
    preparar_audio
    if [[ "$modo" == --banco-descartavel ]]; then
        bash "$RAIZ_ASSISTENTE/scripts/banco-descartavel.sh" --aplicacao
        return
    fi
    if [[ "$modo" == --testes ]]; then
        cd -- "$RAIZ_ASSISTENTE/digital_acess_project"
        if [[ -z "${DISPLAY:-}" ]]; then
            command -v xvfb-run >/dev/null || { echo 'Testes gráficos sem DISPLAY requerem xvfb-run.' >&2; return 1; }
            xvfb-run -a sh ./mvnw clean verify
        else
            sh ./mvnw clean verify
        fi
        return
    fi
    diagnostico_linux
    [[ -n "${DISPLAY:-}" ]] || { echo 'Abra o iniciador em uma sessão gráfica (DISPLAY ausente).' >&2; return 1; }
    cd -- "$RAIZ_ASSISTENTE/digital_acess_project"
    if [[ -f /usr/share/java/java-atk-wrapper.jar ]] &&
       { [[ -f "$JAVA_HOME/lib/libatk-wrapper.so" ]] || compgen -G '/usr/lib/*/jni/libatk-wrapper.so' >/dev/null; }; then
        sh ./mvnw -Pponte-acessibilidade-linux compile exec:exec
    else
        echo 'Ponte Java/Orca ausente: instale libatk-wrapper-java e libatk-wrapper-java-jni para leitura da janela.' >&2
        sh ./mvnw compile exec:exec
    fi
}

if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
    iniciar_linux "$@"
fi
