# Executar no Linux

Implementação atual: identificação externa por AT-SPI, movimento bruto XInput2 para bordas, prioridade de áudio do leitor em PulseAudio/PipeWire-Pulse, ponte Java/Orca e iniciadores Bash. O suporte global é X11; Wayland nativo permanece parcial e é sinalizado na interface.

Requer Bash, **JDK 21 completo**, `unzip` e uma sessão gráfica. Execute os comandos na raiz deste repositório, como usuário comum. O iniciador testa `JAVA_HOME` e, em seguida, o `javac` do `PATH`; aceita somente a versão 21. A primeira compilação exige internet para baixar Maven e dependências.

```bash
bash Iniciar.sh --diagnostico
bash Iniciar.sh
bash Iniciar.sh --banco-descartavel
```

## Dependências no Ubuntu

Exemplo para Ubuntu 24.04/26.04; os nomes e a disponibilidade variam entre versões e repositórios. Consulte `apt-cache policy NOME` se um pacote não existir. Instalar pacotes não comprova funcionamento dos dispositivos e da sessão.

```bash
sudo apt update
sudo apt install openjdk-21-jdk unzip python3 python3-gi \
  gir1.2-atspi-2.0 gir1.2-gtk-3.0 at-spi2-core \
  libx11-6 libxi6 libxtst6 libxext6 libxrandr2 libxinerama1 libxt6t64 \
  libxkbfile1 libxkbcommon-x11-0 libxkbcommon0 libx11-xcb1 libxcb1 libxcb-xkb1 \
  libasound2t64 libasound2-plugins pulseaudio-utils
```

Em distribuições anteriores, ALSA pode usar o nome `libasound2` e Xt o nome `libxt6`. `pulseaudio-utils` fornece `pactl` e `parec`, também usados com o servidor de compatibilidade `pipewire-pulse`. Não é necessário substituir o servidor de áudio da distribuição. O auxiliar usa especificamente **`/usr/bin/python3`**, com PyGObject, AT-SPI 2 e Gdk 3; instalar esses módulos apenas em um ambiente virtual Python não atende esse requisito. O movimento bruto nas bordas também requer `libXi`/XInput2 e `libX11`. Consulte as [dependências nativas do JNativeHook](https://github.com/kwhat/jnativehook#software-and-hardware-requirements).

Referências dos pacotes: [AT-SPI no Ubuntu](https://packages.ubuntu.com/resolute/all/gir1.2-atspi-2.0/filelist) e [libXtst no Ubuntu](https://packages.ubuntu.com/libxtst6).

## X11, Wayland e diagnóstico

Use uma sessão **X11** para avaliar o ponteiro, as bordas e o atalho global. Em Wayland nativo esses recursos globais não são suportados; a janela pode abrir e alguns recursos locais/AT-SPI podem funcionar, conforme o aplicativo. XWayland e WSLg não garantem acesso global a aplicativos Wayland nem ao desktop Windows.

`--diagnostico` informa a sessão declarada, conexão gráfica, importação de AT-SPI/Gdk, bibliotecas nativas, presença da extensão XInput e conexão com o servidor de áudio. Também lista fontes de captura e streams atuais. Disponibilidade de uma biblioteca ou de uma árvore AT-SPI não comprova identificação de todos os elementos. A lista de streams pode estar vazia quando não há fala. O diagnóstico não testa a percepção estéreo, eventos XI2, o registro do atalho ou o leitor de tela de ponta a ponta.

Faça o teste no desktop em que o assistente será usado: mova o mouse entre aplicativos, tente ultrapassar cada borda, identifique botão/link/campo/imagem, pause pelo atalho e escute os sinais junto com a fala. Aplicativos precisam expor seus controles por AT-SPI; canvas, áreas protegidas e aplicativos sem acessibilidade podem permanecer neutros.

## Orca e acessibilidade do Java

Para avaliar leitura da janela Swing pelo Orca, instale os pacotes disponíveis na distribuição:

```bash
sudo apt install orca speech-dispatcher-espeak-ng libatk-wrapper-java libatk-wrapper-java-jni
```

O iniciador ativa a ponte quando encontra `/usr/share/java/java-atk-wrapper.jar` e a biblioteca JNI. O perfil Maven `ponte-acessibilidade-linux` inclui o JAR no classpath e habilita `org.GNOME.Accessibility.AtkWrapper` somente no processo da aplicação. O iniciador não modifica `~/.accessibility.properties`, o JDK ou arquivos pessoais. O teste real confirmou botão e campo Swing expostos por essa ponte no JDK 21. Verifique com Orca a leitura do título, foco, caixas de seleção e ajuda F1 na sessão real. Consulte [Java ATK Wrapper, GNOME](https://wiki.gnome.org/Accessibility/JavaAtkWrapper).

A prioridade para fala requer `pactl`, `parec`, servidor PulseAudio/PipeWire-Pulse acessível e streams identificáveis do leitor. Um stream não reconhecido ou um monitor indisponível pode impedir a pausa automática dos sinais. Verifique com a voz e a saída efetivamente usadas pelo Orca.

## Saída de áudio

Primeiro confira a saída e o volume no painel do sistema. O Java usa ALSA, cuja configuração deve alcançar o dispositivo ou a ponte PulseAudio. O iniciador preserva `ALSA_CONFIG_PATH` e não escreve `~/.asoundrc`.

Para usar explicitamente um arquivo ALSA que você já preparou, somente no processo da aplicação:

```bash
ACESSIBILIDADE_ALSA_CONFIG=/caminho/absoluto/alsa.conf bash Iniciar.sh
```

Se `ALSA_CONFIG_PATH` já estiver definida, ela tem prioridade. O arquivo precisa ser válido para a instalação; não copie configurações WSLg para um desktop Linux sem conferir os dispositivos.

### Inicialização automática no WSLg

Sem configuração explícita de áudio, o iniciador detecta WSLg, verifica acesso ao servidor PulseAudio e o plugin ALSA/Pulse, e usa `scripts/alsa-pulse.conf` apenas no processo iniciado. Não cria nem altera `~/.asoundrc`. Se faltar o plugin, orienta instalar `libasound2-plugins`. Essa adaptação é específica do WSLg; em um desktop Linux comum a configuração de áudio existente é preservada.

O iniciador exporta a sessão classificada para Java e auxiliares Python. X11 explicitamente declarado tem prioridade sobre variáveis Wayland herdadas. WSLg e Wayland não iniciam consultas de posição externas nem o observador de bordas, que não podem fornecer assistência global confiável nesses ambientes. A identificação dos controles da própria janela continua disponível. A interface informa a limitação, e a fala do leitor continua sendo monitorada pelo servidor de áudio.

Falhas persistentes do dispositivo de áudio são informadas uma vez, com novas tentativas de recuperação em segundo plano. Quando o dispositivo volta, há uma mensagem de recuperação; não se repete a mesma falha a cada segundo.

Para experimentar a aplicação com persistência temporária no Ubuntu, instale o PostgreSQL 17+ e execute `bash Iniciar.sh --banco-descartavel`. O script encontra a instalação Linux, cria o banco e o encerra/remove ao sair. Os dados dessa modalidade não são mantidos entre execuções. `bash Iniciar.sh` preserva o modo normal: usa `DB_URL`/configuração existente e, se o banco não responder, informa que as preferências valem somente na sessão. Não redireciona automaticamente para outra instância ou porta.

Na correção de inicialização, o teste real sem variáveis ALSA pré-configuradas encontrou um mixer estéreo e abriu PCM 44100 Hz/16 bits/2 canais. A aplicação permaneceu aberta por 15 segundos sem os erros repetidos do áudio nem consultas de borda no WSLg. A suíte Linux passou em 22 testes Java aplicáveis (5 exclusivos do Windows ignorados) e 30 testes Python, incluindo as integrações opcionais.

## Banco e testes descartáveis

A aplicação aceita `DB_URL`, `DB_USER` e `DB_PASSWORD` no ambiente. O iniciador Linux não inicia nem configura automaticamente um servidor persistente. Para avaliar a aplicação ou a suíte com banco isolado, instale o servidor PostgreSQL **17 ou posterior**. No Ubuntu 26.04, a versão disponível pode ser 18; confira `apt-cache policy postgresql`.

```bash
sudo apt install postgresql xvfb xauth
bash scripts/banco-descartavel.sh --testes
bash scripts/banco-descartavel.sh --aplicacao
```

O script procura os executáveis em `/usr/lib/postgresql/*/bin` (priorizando a versão mais recente) ou no `PATH`. Para selecionar uma instalação:

```bash
PG_BIN=/usr/lib/postgresql/18/bin bash scripts/banco-descartavel.sh --testes
```

Ele usa `initdb`, inicia um cluster temporário acessível em `127.0.0.1:55434`, cria uma base `acessibilidade_teste_*`, aplica `database/schema.sql` com parada em erro e executa `clean verify -Dteste.postgres=true`. Para outra porta livre, passe `--porta 55435`. A conexão local usa autenticação `trust` exclusivamente nesse cluster descartável; não use esse procedimento para um banco de produção. Execute como usuário comum: [PostgreSQL proíbe executar initdb como root](https://www.postgresql.org/docs/18/app-initdb.html).

Ao terminar, inclusive após erro ou interrupção tratável, o script para o cluster antes de remover a pasta temporária. Se a parada falhar, preserva a pasta e mostra o caminho. `SIGKILL`, desligamento e falha do sistema não podem ser tratados pelo script. A instância persistente do usuário não é alterada. Em `--aplicacao`, o banco existe até fechar o programa.

Para a suíte sem banco:

```bash
bash Iniciar.sh --testes
```

O perfil Maven Linux também executa a suíte Python dos auxiliares com `/usr/bin/python3`. Se `DISPLAY` estiver ausente, os dois modos de testes usam `xvfb-run`. Xvfb permite testes de interface automatizados, mas não valida áudio real, Orca nem integrações globais do desktop do usuário. `--aplicacao` requer uma sessão gráfica real. Resultados de WSL/Xvfb devem ser registrados separadamente da validação em desktop Linux com leitor de tela.

### Verificação automatizada em 29/11/2026

Ubuntu 26.04/WSL2, JDK 21, PostgreSQL 18 descartável: `clean verify` aprovado; 21 testes Java executados e 5 específicos do Windows ignorados. A rodada completa dos auxiliares passou em 25 testes Python, incluindo GTK externo, Swing/Java ATK externo, evento XInput2 real via XTest e áudio real de stream de teste identificado como speech-dispatcher. A correção de contêiner Java sem dimensões foi exercitada antes e depois da alteração. A regressão Windows/JDK21/PostgreSQL17 passou em 26 testes. O script criou o cluster, aplicou o esquema e parou o servidor antes de remover a pasta.

Na sessão Xvfb com Openbox, o iniciador abriu a aplicação com a ponte Java ATK. O log do Orca 50 registrou `Identificar elementos por som`, `check box checked` e a descrição do controle. Isso comprova o anúncio observado; não substitui avaliação completa de todas as telas por escuta. O teste de prioridade monitora somente áudio do stream do leitor, sem gravar arquivos nem capturar microfone. Conforto auditivo, movimentos físicos nas quatro bordas e múltiplos monitores devem ser conferidos no desktop de uso. Na rodada inicial o Java não encontrou saída de áudio; a configuração ALSA/PulseAudio por processo descrita acima permitiu abertura e emissão na verificação específica.

Para repetir as integrações opcionais, com as dependências acima, `dbus-x11`, `xvfb`, `xauth`, `javac`, `paplay` e servidor Pulse acessível:

```bash
INTEGRACAO_ATSPI=1 RUN_X11_INTEGRATION=1 RUN_PULSE_INTEGRATION=1 \
XDG_SESSION_TYPE=x11 GDK_BACKEND=x11 WAYLAND_DISPLAY= \
dbus-run-session -- xvfb-run -a /usr/bin/python3 -m unittest discover \
  -s digital_acess_project/src/test/linux -p 'test_*.py' -v
```

Configure idioma e voz em português nas preferências do Orca/Speech Dispatcher conforme sua instalação; a aplicação não possui narrador próprio.
