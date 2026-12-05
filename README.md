# Assistente de acessibilidade digital

Aplicação desktop que utiliza sons para orientar a posição do ponteiro e indicar elementos da interface, destinada a pessoas cegas ou com baixa visão. Desenvolvida como MVP na disciplina **PEX0162 - Engenharia de Software**, da Universidade Federal Rural do Semi-Árido (UFERSA), Centro Multidisciplinar de Pau dos Ferros.

**Situação:** MVP implementado, em revisão e validação pela equipe. A versão descrita está na branch `feature/reestruturacao-acessibilidade`, revisão `3a7f2d8`, analisada em **01/12/2026**.

- [Repositório oficial](https://github.com/Victor350br/Acessibilidade-digital-para-deficientes-visuais)
- [Código da versão em revisão](https://github.com/Victor350br/Acessibilidade-digital-para-deficientes-visuais/tree/feature/reestruturacao-acessibilidade)
- [Protótipo e demonstração](#protótipo-e-demonstração)
- [Como executar](#como-executar)
- [Backlog e status](#backlog-e-status)

## Problema e objetivo

Pessoas com deficiência visual podem encontrar dificuldades para compreender a posição do ponteiro e localizar elementos durante a navegação no computador. O levantamento do projeto incluiu uma entrevista com um usuário de tecnologias assistivas, registrada no PDF de transcrição presente na raiz do repositório.

O objetivo é oferecer orientação sonora complementar aos leitores de tela: a posição modifica o som, e o tipo de elemento determina o sinal emitido. A proposta busca apoiar a navegação e a autonomia; sua eficácia e seu conforto em uso prolongado ainda precisam de avaliação com o público-alvo.

O aplicativo produz sinais sonoros. A leitura de nomes, textos e instruções é realizada pelo leitor de tela do usuário, como NVDA, JAWS ou Orca, conforme a plataforma e a configuração de acessibilidade.

## Principais funcionalidades

| Funcionalidade | Comportamento atual |
| --- | --- |
| Orientação do ponteiro | Tom contínuo durante o movimento, com posição estéreo e frequência correspondente à altura da tela. |
| Identificação de elementos | Reconhecimento de botões, links, campos de texto e imagens pelos metadados de acessibilidade. |
| Aviso de borda | Três pulsos ao tentar mover o mouse além de uma extremidade externa, em plataformas compatíveis. |
| Controles independentes | Orientação e identificação podem ser habilitadas separadamente. |
| Pausa e retomada | Atalho global padrão `Ctrl + Alt + A`, com letra configurável de A a Z. |
| Volume | Ajuste de 0 a 100% para os sinais do assistente. |
| Ajuda acessível | `F1` abre instruções textuais e exemplos dos três sinais de elemento. |
| Preferências | PostgreSQL opcional para recuperar volume, seleção de orientação e atalho entre execuções. |
| Prioridade da fala | Suspensão dos sons quando é detectada atividade de áudio em uma sessão reconhecida do leitor de tela. |

O reconhecimento externo depende de cada aplicativo expor seus controles à tecnologia de acessibilidade do sistema operacional. Áreas desenhadas sem metadados, controles protegidos e certas janelas elevadas podem não ser identificados.

## Protótipo e demonstração

O protótipo funcional disponível é a própria aplicação desktop executável a partir do código desta branch. A interface contém uma janela principal, o diálogo de configuração do atalho e a ajuda com exemplos sonoros.

**Link publicado de protótipo navegável: pendente de fornecimento pela equipe.** Não foi localizado um endereço de protótipo no repositório analisado. O link para o código acima permite obter a aplicação, mas não oferece uma demonstração navegável no navegador. O documento de entrega exige um link do protótipo; a equipe deve disponibilizar esse acesso ou confirmar com a professora a forma de entrega do protótipo desktop.

Para demonstrar o MVP localmente:

1. Execute o iniciador da plataforma e abra a ajuda com `F1`.
2. Habilite apenas a orientação e mova o mouse para esquerda, direita, cima e baixo.
3. Habilite a identificação e permaneça sobre um botão, um campo de texto e uma imagem sem ação em aplicativos acessíveis.
4. Alterne cada opção separadamente e demonstre a pausa pelo atalho.
5. Com banco configurado, altere volume ou orientação, feche e reabra para demonstrar a persistência.

## Tecnologias e ferramentas

| Tecnologia | Uso no projeto |
| --- | --- |
| Java / JDK 21 | Linguagem e ambiente principal; compilação configurada com `release 21`. |
| Swing e Java Accessibility | Interface desktop, navegação por teclado, nomes e descrições acessíveis. |
| Java Sound | Síntese e reprodução PCM estéreo em 44.100 Hz e 16 bits. |
| Filtros binaurais KEMAR | Filtragem espacial dos sinais de orientação e identificação. |
| Maven 3.9.11 pelo Maven Wrapper | Dependências, compilação, execução e verificação. |
| PostgreSQL e JDBC | Persistência relacional opcional; driver PostgreSQL JDBC `42.7.14`. |
| JNativeHook 2.2.2 | Captura do atalho global no Linux/X11. |
| C# / .NET Framework 4.x | Auxiliar nativo de acessibilidade, movimento do mouse, áudio do leitor e atalho no Windows. |
| UI Automation e MSAA | Consulta de elementos acessíveis no Windows. |
| Python 3, PyGObject, AT-SPI e Gdk 3 | Auxiliares de identificação de elementos e integração com o desktop Linux. |
| X11 e XInput2 | Observação de movimento bruto para detectar tentativas de ultrapassar bordas no Linux. |
| ALSA e PulseAudio/PipeWire-Pulse | Saída de áudio Java e monitoramento de streams reconhecidos do leitor no Linux. |
| JUnit 4.13.2 e Python unittest | Testes automatizados de lógica, interface e integrações. |

Ferramentas de desenvolvimento e apoio: **Visual Studio Code**, **Git**, **GitHub**, **pgAdmin**, **PowerShell**, **Bash** e **WSL2/Ubuntu**. Os testes Linux também utilizam **Xvfb**, **XTest** e sessões de desktop controladas. **NVDA, JAWS e Orca** são leitores externos usados como referência de compatibilidade; o aplicativo não os instala automaticamente.

## Arquitetura mínima

A aplicação segue uma organização MVC, com classes de persistência e adaptadores específicos de cada sistema operacional.

| Componente | Responsabilidade |
| --- | --- |
| `Digital_acess_project` | Cria os modelos, a janela, os DAOs e o controlador na thread de eventos Swing. |
| `view/mainTela` | Apresenta opções, volume, estado, configuração de atalho e acesso à ajuda. |
| `view/Instrucoes` | Exibe o texto de ajuda e os botões de demonstração sonora. |
| `controller/AcessibilidadeController` | Coordena ações da interface, preferências, pausa, ajuda e registro do atalho. |
| `controller/MonitoramentoSonoro` | Coordena posição, identificação, sons, bordas e prioridade da fala em tarefas separadas da interface. |
| `controller/SequenciaLimite` | Controla a sequência de três pulsos de extremidade. |
| `model` | Representa configurações, atalhos, posição, elementos e regras de geração e espacialização do áudio. |
| `platform` | Integra Java aos auxiliares Windows/Linux e consulta a acessibilidade dos próprios controles Swing. |
| `dao` | Lê e grava configurações, atalhos e catálogo de tipos usando consultas JDBC parametrizadas. |
| `database` | Abre conexões e oferece uma verificação de conexão e presença das tabelas. |

### Fluxo básico

```mermaid
flowchart TD
    A[Iniciador da plataforma] --> B[Aplicação Java e interface Swing]
    B --> C[Controlador]
    C --> D[Carregar preferências pelos DAOs]
    D --> E[(PostgreSQL opcional)]
    C --> F[Monitorar ponteiro e opções ativas]
    F --> G[Consultar elementos e eventos da plataforma]
    G --> H[Classificar elemento ou área neutra]
    H --> I[Gerar e espacializar o sinal]
    I --> J[Saída de áudio]
    K[Atividade reconhecida do leitor] --> L[Pausar sinais durante a fala]
    L --> I
    B --> M[Alterar volume, orientação ou atalho]
    M --> C
    C --> N[Salvar preferências pelos DAOs]
    N --> E
```

Ao iniciar, o sistema tenta recuperar as preferências. Sem conexão, a janela continua disponível e informa que os ajustes valem durante a sessão. A posição e os elementos detectados são processados em memória. A reprodução e a consulta externa não são executadas na thread de eventos da interface. Ao fechar, o controlador solicita o encerramento dos observadores e da saída de áudio.

### Estrutura do projeto

```text
.
├── README.md
├── Iniciar.cmd                       # Iniciador Windows
├── Iniciar-banco.cmd                 # Banco local Windows já preparado
├── Iniciar.sh                        # Iniciador e diagnóstico Linux
├── database/
│   └── schema.sql                    # Esquema das três tabelas
├── scripts/
│   ├── banco-descartavel.ps1          # Banco isolado Windows
│   ├── banco-descartavel.sh           # Banco isolado Linux
│   └── alsa-pulse.conf               # Ponte de áudio usada no WSLg
├── docs/
│   ├── revisao-equipe.md              # Roteiro de revisão e testes manuais
│   ├── validacao-requisitos.md        # Evidências históricas por requisito
│   └── linux.md                      # Dependências e limitações Linux
├── .vscode/                          # Configurações de execução e compilação
└── digital_acess_project/            # Módulo Maven
    ├── pom.xml
    ├── mvnw
    ├── mvnw.cmd
    ├── .mvn/wrapper/
    └── src/
        ├── main/
        │   ├── java/com/mycompany/digital_acess_project/
        │   │   ├── Digital_acess_project.java
        │   │   ├── controller/
        │   │   ├── model/
        │   │   ├── view/
        │   │   ├── platform/
        │   │   ├── dao/
        │   │   └── database/
        │   ├── resources/audio/kemar.bin
        │   ├── resources/linux/       # elementos.py, borda.py e fala.py
        │   └── windows/               # Código C# e scripts de compilação
        └── test/
            ├── java/                 # Testes JUnit
            └── linux/                # Testes unittest
```

O código principal está em `digital_acess_project/src`, conforme a estrutura padrão Maven. A pasta `target`, criada na compilação, contém artefatos gerados.

## Como executar

Execute os comandos a partir da raiz do repositório, exceto quando indicado. A primeira compilação precisa de internet para baixar Maven e dependências. É necessário um **JDK 21 completo**, uma sessão gráfica e uma saída de áudio estéreo disponível. Fones estéreo são recomendados para avaliar a direção dos sinais.

### Obter a versão em revisão

```bash
git clone --branch feature/reestruturacao-acessibilidade --single-branch https://github.com/Victor350br/Acessibilidade-digital-para-deficientes-visuais.git
cd Acessibilidade-digital-para-deficientes-visuais
```

### Windows

Requisitos adicionais: **Windows PowerShell** e **.NET Framework 4.x com o compilador C# disponível**. O perfil Maven Windows compila o auxiliar nativo durante a construção do projeto. Configure `JAVA_HOME` para a pasta do JDK 21, contendo `bin/java.exe` e `bin/javac.exe`.

Abra `Iniciar.cmd` com dois cliques ou use o PowerShell:

```powershell
.\Iniciar.cmd
```

O iniciador encontra o JDK 21, tenta iniciar o banco local padrão se não houver `DB_URL` explícita e abre o programa com o Maven Wrapper. Para abrir sem tentar iniciar esse servidor local:

```powershell
.\Iniciar.cmd --sem-iniciar-banco
```

Essa opção apenas dispensa a tentativa de iniciar o servidor; a aplicação ainda tenta carregar as preferências da conexão configurada.

Execução direta pelo Maven, com JDK 21 configurado no terminal:

```powershell
cd digital_acess_project
.\mvnw.cmd compile exec:exec
```

No VS Code, abra a raiz, configure o Java Runtime para JDK 21 e selecione **Executar assistente de acessibilidade** em Executar e Depurar (`F5`). Para uso com NVDA ou JAWS, habilite a Java Access Bridge no JDK efetivamente usado pela aplicação. Quando a ferramenta estiver disponível nesse JDK, execute no PowerShell:

```powershell
& "$env:JAVA_HOME\bin\jabswitch.exe" -enable
```

Reabra o aplicativo e confira o anúncio dos nomes, papéis e estados dos controles com o leitor.

### Linux

Além do JDK 21, são necessários Bash, `unzip`, `/usr/bin/python3`, PyGObject, AT-SPI 2, Gdk 3 e as bibliotecas de áudio e X11. Os comandos de instalação por distribuição estão no [guia Linux](docs/linux.md).

```bash
bash Iniciar.sh --diagnostico
bash Iniciar.sh
```

Para leitura da interface Swing pelo Orca, instale também a ponte Java ATK, incluindo o JAR e a biblioteca JNI. O iniciador habilita o perfil `ponte-acessibilidade-linux` quando encontra esses componentes.

| Ambiente | Cobertura atual |
| --- | --- |
| Windows | Integrações de elementos, bordas, atalho e atividade do leitor implementadas; dependem do aplicativo externo e da sessão. |
| Linux X11 | Integrações globais implementadas; requerem dependências, acessibilidade ativa e validação no desktop de uso. |
| Linux Wayland | Suporte parcial. O aplicativo desabilita identificação externa por coordenadas, observação de bordas e atalho global. |
| WSLg | Permite executar a interface Linux, com adaptação de áudio por processo. Não oferece assistência global ao desktop Windows. |

No WSLg, o iniciador usa a ponte ALSA/Pulse automaticamente quando os componentes necessários estão disponíveis. Preserva `ALSA_CONFIG_PATH` explícita e não altera `~/.asoundrc`. Para assistir aplicativos do Windows, execute a versão Windows por `Iniciar.cmd`.

## Operação e sinais sonoros

As opções **Orientar posição do ponteiro** e **Identificar elementos por som** são independentes. Desmarcar uma mantém a outra disponível. O atalho pausa as duas funções e retoma a seleção anterior; quando ambas estão desmarcadas, ele ativa as duas.

| Ação | Tecla ou controle |
| --- | --- |
| Pausar ou retomar | `Ctrl + Alt + A`, por padrão |
| Trocar a letra do atalho | **Configurar atalho**, ou `Alt + A` |
| Selecionar orientação | `Alt + O` |
| Selecionar identificação | `Alt + E` |
| Percorrer controles | `Tab` e `Shift + Tab` |
| Marcar ou desmarcar | `Espaço` sobre a opção |
| Ajustar volume | Setas sobre o controle de volume |
| Abrir ajuda | `F1` |
| Fechar ajuda | `Esc` |

A interface utiliza texto de 18 pontos, alto contraste, caixas de seleção ampliadas e destaque de foco. A ajuda contém instruções e exemplos de clicável, campo e imagem. Durante a ajuda, a navegação sonora pausa; os exemplos respeitam o volume escolhido.

| Situação | Sinal e comportamento |
| --- | --- |
| Movimento em área neutra | Tom contínuo com início e término suaves. O encerramento começa após 200 ms de imobilidade; o tempo até o silêncio audível também depende da fila e do dispositivo. |
| Botão, link ou ícone acionável | Toque curto de 60 ms, repetido enquanto o ponteiro permanece sobre o controle. |
| Campo de texto | Dois toques suaves em um sinal de aproximadamente 115 ms, repetido enquanto o ponteiro permanece sobre o campo. |
| Imagem sem ação | Acorde de 140 ms, uma vez ao identificar a imagem na posição consultada. |
| Tentativa de ultrapassar borda | Três pulsos de 800 Hz, de 70 ms, com inícios separados por aproximadamente 140 ms. |
| Retomada da assistência | Confirmação de 1.000 Hz por 140 ms. |
| Pausa da assistência | Confirmação de 450 Hz por 140 ms. |
| Falha no registro do atalho | Aviso de 320 Hz por 140 ms; no Windows, uma combinação ocupada preserva o atalho anterior. |

Os sinais de orientação e elementos acompanham esquerda/direita e usam frequência base de **400 Hz embaixo a 1.200 Hz em cima**, com filtragem binaural. A cadência dos avisos repetidos varia continuamente entre **720 ms à esquerda**, **500 ms no centro** e **280 ms à direita**, medida entre os inícios dos sinais.

Botões e links continuam representados por tipos distintos no código, mas compartilham o mesmo sinal de clicável. Uma imagem dentro de um controle acionável deve receber a classificação do controle. O movimento cancela o aviso da posição anterior e o sistema reavalia o elemento sob o ponteiro. A percepção espacial varia conforme a pessoa, os fones e a saída de áudio.

## Banco de dados

O PostgreSQL é opcional para a assistência sonora e serve para **persistir preferências**. A aplicação utiliza a primeira configuração encontrada ou cria uma configuração padrão. Não possui autenticação de usuários nem seleção de múltiplos perfis na interface.

| Tabela | Conteúdo e uso |
| --- | --- |
| `configuracao_usuario` | Identificador, `volume_beep`, `volume_voz` e `rastreador_ativo`. A interface salva o volume dos sinais e a seleção de orientação. |
| `atalho_global` | Atalhos associados à configuração. A ação usada pelo aplicativo é `alternar_assistencia`. |
| `tipo_elemento_interface` | Catálogo com nome e caminho de efeito sonoro, com DAO implementado. A reprodução atual sintetiza os sinais em código e não carrega esses caminhos. |

`atalho_global.id_configuracao` referencia `configuracao_usuario.id_configuracao`, com atualização e exclusão em cascata. O esquema está em [database/schema.sql](database/schema.sql).

O campo `volume_voz` existe no modelo e no banco, mas não controla o volume do NVDA, JAWS ou Orca. A opção de identificação e a pausa global são estados de sessão. Coordenadas do mouse, histórico de deslocamentos, nomes dos controles e áudio do usuário não são gravados nessas tabelas.

### Conexão persistente

| Parâmetro | Valor padrão |
| --- | --- |
| Host | `localhost` |
| Porta | `5434` |
| Banco | `acessibilidade_db` |
| Usuário | `app_acessibilidade` |
| URL JDBC | `jdbc:postgresql://localhost:5434/acessibilidade_db` |

Configure a senha em `DB_PASSWORD` no ambiente do processo ou no arquivo de senhas PostgreSQL apropriado à plataforma (`%APPDATA%\postgresql\pgpass.conf` no Windows ou `~/.pgpass` no Linux). O formato é `host:porta:banco:usuario:senha`. A senha deve ser configurada localmente, sem ser incluída no repositório.

Para uma instalação nova do PostgreSQL 17 no Windows, com servidor já respondendo em `5434`, execute uma vez na raiz:

```powershell
$pg = 'C:\Program Files\PostgreSQL\17\bin'
& "$pg\createuser.exe" -h localhost -p 5434 -U postgres --pwprompt app_acessibilidade
& "$pg\createdb.exe" -h localhost -p 5434 -U postgres -O app_acessibilidade acessibilidade_db
& "$pg\psql.exe" -h localhost -p 5434 -U app_acessibilidade -d acessibilidade_db -v ON_ERROR_STOP=1 -f .\database\schema.sql
.\Iniciar.cmd --verificar-banco
```

Crie o usuário e o banco apenas se ainda não existirem. A criação de uma instância persistente e sua configuração de porta são etapas de instalação do PostgreSQL. `Iniciar-banco.cmd` inicia uma configuração local já preparada; não instala nem cria um servidor em outra máquina.

Para usar uma instância existente em outra porta, configure a conexão antes de iniciar. Exemplo no PowerShell, para `5432`:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/acessibilidade_db'
$env:DB_USER = 'app_acessibilidade'
.\Iniciar.cmd
```

Com `DB_URL` explícita, o iniciador Windows não tenta iniciar o banco padrão. O iniciador Linux não inicia um servidor persistente automaticamente. A ausência do banco mantém a aplicação em modo de sessão, com aviso na interface.

### Banco descartável para demonstração

No Windows, o script requer PostgreSQL 17 no caminho `C:\Program Files\PostgreSQL\17\bin`:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\banco-descartavel.ps1 -Modo Aplicacao
```

No Linux, instale PostgreSQL 17 ou posterior e execute como usuário comum:

```bash
bash Iniciar.sh --banco-descartavel
```

Os scripts criam um cluster temporário em `127.0.0.1:55434`, aplicam o esquema e abrem a aplicação. A porta precisa estar livre. Ao fechar, encerram o servidor e removem os dados temporários. Usam autenticação local sem senha apenas nesse ambiente descartável. Para escolher outra porta, utilize `-Porta 55435` no script PowerShell ou `--porta 55435` em `scripts/banco-descartavel.sh --aplicacao`.

### Visualizar a persistência

No pgAdmin, conecte ao mesmo host, porta, banco e usuário utilizados pelo aplicativo. Abra o Query Tool e execute:

```sql
SELECT id_configuracao, volume_beep, rastreador_ativo
FROM configuracao_usuario
ORDER BY id_configuracao;

SELECT id_atalho, id_configuracao, acao, tecla_modificadora, tecla_acao
FROM atalho_global
ORDER BY id_atalho;
```

Altere o volume ou a seleção de orientação e execute a consulta novamente. Para observar o atalho, troque a letra pelo diálogo. A consulta precisa ser reexecutada para mostrar os novos valores; o Query Tool não atualiza automaticamente o resultado já exibido. No modo descartável, use o nome `acessibilidade_teste_*` mostrado pelo script e a porta temporária. A localização do mouse não aparece nessas consultas, pois não é persistida.

## Backlog e status

As histórias HU01 a HU08 provêm da documentação acadêmica anterior. A prioridade abaixo organiza a revisão do MVP: **alta** para navegação, identificação e controle; **média** para personalização. HU01 a HU03 aparecem agrupadas no documento de origem e são mantidas assim para preservar a identificação original.

“Implementado” indica existência do recurso no código, dentro dos limites de plataforma descritos. Não representa homologação completa com usuários.

| História ou item | Necessidade | Prioridade | Status | Evidência ou pendência |
| --- | --- | --- | --- | --- |
| HU01 a HU03 | Configurar e controlar a assistência por atalhos globais. | Alta para controle; média para personalização | Implementado | `AtalhoGlobal`, `AtalhoSistema` e diálogo do controlador; combinação fixa Ctrl+Alt e letra A-Z. Recurso global depende da plataforma. |
| HU04 | Receber orientação sonora para compreender a posição do ponteiro. | Alta | Implementado | `PosicaoMouse`, `Orientacao`, `SomOrientacao` e `Beep`; conforto e percepção exigem avaliação humana. |
| HU05 | Identificar botões e links por sons distintos. | Alta | Parcialmente implementado | Os dois tipos são reconhecidos, mas compartilham o mesmo som. A distinção exigida na história original ainda não está atendida integralmente. |
| HU06 | Reconhecer campos de texto por sinal específico. | Alta | Implementado | Tipo `CAMPO_TEXTO` e sinal de dois toques em `SomElemento`. |
| HU07 | Operar a interface por teclado. | Alta | Implementado | Tab, Shift+Tab, Espaço, setas, mnemônicos e ajuda F1. A navegação descrita refere-se aos controles do assistente. |
| HU08 | Usar leitor de tela junto à assistência sem sobreposição inadequada. | Alta | Parcialmente implementado | Nomes e papéis acessíveis e observadores de áudio disponíveis; leitura completa com JAWS e convivência por escuta ainda precisam de validação. |
| HU09 | Ler textos e livros com voz própria e controle de reprodução. | A validar | Não implementado | Ampliação prevista para análise, fora do MVP atual. |
| Complemento: imagens | Sinalizar uma imagem sem ação. | Alta | Implementado | Tipo `IMAGEM` e acorde; não realiza descrição semântica do conteúdo. |
| Complemento: bordas | Avisar tentativa de ultrapassar extremidade. | Alta | Implementado | Raw Input no Windows e XInput2 no Linux/X11; avaliação com mouse físico e múltiplos monitores continua necessária. |
| Complemento: preferências | Recuperar volume, orientação e atalho. | Média | Implementado | DAOs, PostgreSQL e testes de persistência com banco descartável. |
| Complemento: ajuda | Explicar o funcionamento com conteúdo acessível e exemplos. | Alta | Implementado | `Instrucoes`, F1, exemplos e retorno por Esc. |
| Entrega: acesso ao protótipo | Disponibilizar o link exigido no projeto final. | Alta | Não implementado | Endereço publicado não localizado; disponibilização e permissões de acesso pendentes. |

### Rastreabilidade dos requisitos

| Requisito | Componentes relacionados |
| --- | --- |
| RF01 - rastreamento do ponteiro | `PosicaoMouse`, `Orientacao` e `MonitoramentoSonoro`. |
| RF02 - emissão sonora | `Beep`, `SomOrientacao`, `SomElemento` e `EspacializacaoVertical`. |
| RF03 - identificação dos componentes | `DetectarElementos`, auxiliares UI Automation/MSAA e `elementos.py`. |
| RF04 - atalhos globais configuráveis | `AtalhoGlobal`, `AtalhoSistema`, controlador e auxiliar Windows/JNativeHook. |
| RNF01 - interface simples | `mainTela`, instruções, foco e operação por teclado. |
| RNF02 e RNF04 - convivência com leitores de tela | Metadados Swing, Java Access Bridge/Java ATK e observadores de atividade sonora. |
| RNF03 - resposta rápida | Execução separada de áudio, consulta externa e persistência; consultas externas com limites. |

RF significa requisito funcional; RNF, requisito não funcional; HU, história de usuário. A rastreabilidade relaciona os requisitos ao código, enquanto os limites e as validações pendentes estão descritos neste README e nos documentos de apoio.

## Testes e validação

O repositório possui testes de orientação, mapeamento de frequência e canais, continuidade e encerramento do som, sinais de elementos, controles independentes, sequência de borda, metadados acessíveis, foco, ajuda, atalhos e persistência. Os auxiliares Linux possuem testes de classificação, sessões, configuração de áudio, bordas e identificação de streams do leitor.

Para executar a suíte Java no Windows, com JDK 21 e sessão gráfica:

```powershell
cd digital_acess_project
.\mvnw.cmd clean verify
```

Para incluir a persistência em banco isolado, execute na raiz:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\banco-descartavel.ps1 -Modo Testes
```

No Linux:

```bash
bash Iniciar.sh --testes
bash scripts/banco-descartavel.sh --testes
```

O segundo comando inclui PostgreSQL. O perfil Linux executa também os testes Python. Sem `DISPLAY`, os iniciadores de testes utilizam `xvfb-run`, que precisa estar instalado. Testes específicos do Windows são ignorados em outras plataformas; testes PostgreSQL exigem ativação e banco descartável. Integrações opcionais Linux dependem de variáveis e serviços descritos no [guia Linux](docs/linux.md).

Consulte as [evidências históricas](docs/validacao-requisitos.md), o [guia Linux](docs/linux.md) e o [roteiro da equipe](docs/revisao-equipe.md). Esses registros contêm rodadas de versões intermediárias e não equivalem a uma execução atual de toda a suíte. A atualização deste README foi uma análise estática do código e da documentação, sem nova execução da aplicação ou dos testes.

Ainda precisam de validação manual: conforto auditivo prolongado, distinção dos sinais com fones, acionamento físico do atalho com outro aplicativo em foco, mouse físico nas bordas, múltiplos monitores e leitura completa das telas com os leitores utilizados. A execução em WSL/Xvfb não comprova cobertura de um desktop Linux completo.

## Solução de problemas

| Sintoma | Verificação recomendada |
| --- | --- |
| JDK 21 não encontrado | Confira `JAVA_HOME`, a existência de `javac` e a versão 21 no terminal usado para iniciar. |
| Falha ao compilar o auxiliar Windows | Confira Windows PowerShell e o compilador do .NET Framework 4.x. Use a compilação Maven antes de iniciar a classe Java. |
| Banco sem resposta | Confira o servidor e a porta. O iniciador local Windows requer uma configuração já preparada; em outra máquina, configure o PostgreSQL ou use o modo descartável. |
| Autenticação recusada | Confira host, porta, usuário e senha. Instâncias em 5432, 5434 e 55434 podem ter credenciais diferentes. |
| Tabelas ausentes | Aplique `database/schema.sql` ao banco correto e execute a verificação de conexão. |
| Som indisponível | Confira saída estéreo, volume do sistema, volume do assistente, seleções e pausa. No WSLg, confira `libasound2-plugins` e o diagnóstico. |
| Elemento não identificado | Confira se o aplicativo expõe informações acessíveis, se o controle está habilitado e se a sessão é compatível. |
| Atalho ocupado | Escolha outra letra no diálogo. No Linux/Wayland e WSLg, use os controles locais da janela. |
| Leitor não anuncia a interface Java | Confira Java Access Bridge no Windows ou Java ATK no Linux e reabra o aplicativo. |

## Evolução e limites do MVP

O MVP transforma os requisitos de orientação, identificação e controle em uma interface funcional, regras de áudio, integrações de plataforma e persistência de preferências. A separação entre interface, regras, acesso a dados e sistema operacional permite manter cada parte com responsabilidades definidas.

O desenvolvimento segue em revisão pela equipe antes da integração na `main`. As próximas prioridades são validar o acesso ao protótipo exigido na entrega, decidir o tratamento da distinção sonora entre botão e link e concluir os testes manuais com leitores de tela e público-alvo.

A versão atual não implementa narrador próprio, leitura de livros, descrição semântica de imagens, conversão para Braille ou interpretação inteligente de conteúdo. Esses itens são ampliações a validar no levantamento original. A tabela de narrador do modelo conceitual anterior também não faz parte do esquema SQL atual, composto pelas três tabelas descritas acima.

Para o pitch técnico, o documento da Unidade III prevê **5 minutos de apresentação e 5 minutos de arguição**. Uma demonstração objetiva pode distribuir o tempo entre problema e público-alvo, orientação e identificação, interface acessível, arquitetura e persistência, encerrando com o status e os limites conhecidos.

## Equipe

- Antonio Andson de Oliveira Rocha
- Gabriel José do Nascimento
- Sophia Hellen Pires da Silveira
- Victor Hugo de Oliveira

**Instituição:** Universidade Federal Rural do Semi-Árido (UFERSA), Centro Multidisciplinar de Pau dos Ferros, Departamento de Engenharias e Tecnologia.

**Disciplina:** PEX0162 - Engenharia de Software, 2026.2.

**Professora:** Huliane Medeiros da Silva.

## Créditos de áudio

Os filtros binaurais utilizam um subconjunto das medições de Bill Gardner e Keith Martin, *HRTF Measurements of a KEMAR Dummy-Head Microphone*, MIT Media Lab, 1994, relatório técnico nº 280. Consulte as [medições e condições de uso](https://sound.media.mit.edu/resources/KEMAR.html).

## Documentação de apoio

- [Revisão e testes pela equipe](docs/revisao-equipe.md)
- [Validação histórica dos requisitos](docs/validacao-requisitos.md)
- [Execução e compatibilidade Linux](docs/linux.md)
- [Esquema do banco de dados](database/schema.sql)
- [Configuração de construção do módulo](digital_acess_project/pom.xml)

Os links relativos deste README são destinados à sua utilização na raiz do repositório. A documentação acadêmica anterior e o arquivo `Projeto_Final_ES-2026.2.pdf` fundamentam a descrição do escopo e dos critérios de entrega; sua disponibilidade no repositório deve ser conferida pela equipe.
