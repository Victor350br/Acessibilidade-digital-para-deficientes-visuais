# Assistente de acessibilidade digital

Versão em revisão pela equipe: consulte o [roteiro de execução e testes](docs/revisao-equipe.md) antes da integração na `main`.

Aplicação desktop em Java para pessoas cegas ou com baixa visão. O assistente complementa leitores de tela com sons para orientar a posição do ponteiro e distinguir elementos da interface.

## Abrir no Windows

1. Abra a pasta que contém este README e o arquivo **Iniciar.cmd**.
2. Dê dois cliques em **Iniciar.cmd**. Ele localiza o JDK 21, inicia o banco local se estiver configurado, compila o projeto e abre a janela do assistente. Na primeira execução, o Maven baixa as dependências.
3. Na janela, deixe **Orientar posição do ponteiro** e **Identificar elementos por som** marcados. Para pausar ou retomar, use `Ctrl + Alt + A`.

Requisitos: **JDK 21** e Windows com **.NET Framework 4.x**. O PostgreSQL 17 é opcional e é usado para salvar as preferências. O iniciador usa um JDK 21 válido em `JAVA_HOME`, na instalação local do assistente ou no `PATH`.

### Pelo terminal

Abra o PowerShell na pasta que contém este README. Use o comando equivalente à ação desejada:

```powershell
.\Iniciar.cmd                         # Iniciar banco e abrir o assistente
.\Iniciar-banco.cmd --sem-pausa        # Iniciar somente o PostgreSQL local
.\Iniciar.cmd --verificar-banco        # Conferir conexão e as três tabelas
.\Iniciar.cmd --sem-iniciar-banco      # Abrir sem tentar iniciar o PostgreSQL
```

### Pelo VS Code

Abra a pasta que contém este README e `.vscode`. Para usar a persistência, execute `.\Iniciar-banco.cmd --sem-pausa` uma vez no terminal. Depois selecione **Executar assistente de acessibilidade** em **Executar e Depurar** e pressione `F5`.

Para executar o código diretamente com Maven no Windows, acesse o módulo e use um terminal com `JAVA_HOME` apontando para o JDK 21:

```powershell
cd digital_acess_project
.\mvnw.cmd compile exec:exec
```

## Abrir no Linux

Na raiz do projeto, execute `bash Iniciar.sh --diagnostico` para conferir as capacidades disponíveis e `bash Iniciar.sh` para abrir. Requer JDK 21, `unzip` e as dependências de acessibilidade e áudio descritas no [guia Linux](docs/linux.md).

No WSLg, o iniciador prepara a ponte de áudio automaticamente, preservando configurações explícitas. Use `bash Iniciar.sh --banco-descartavel` para abrir com PostgreSQL temporário (requer servidor PostgreSQL 17+ instalado no Linux). Os dados desse modo são descartados ao encerrar.

Use X11 para os recursos globais. Em Wayland nativo, mouse, bordas e atalho globais não são suportados; XWayland/WSLg não garantem essa cobertura. Para testes com PostgreSQL 17 ou posterior, execute `bash scripts/banco-descartavel.sh --testes`; use `--aplicacao` para abrir com uma base temporária. `--testes` inclui as suítes Java e Python no Linux. O guia inclui dependências Ubuntu, Orca, diagnóstico, áudio e limites de validação.

Use fones estéreo para perceber a posição horizontal. No Windows, o reconhecimento de elementos externos depende das informações de acessibilidade fornecidas pelo aplicativo sob o ponteiro. No Linux, use uma sessão X11 para operar o rastreamento e o atalho global.

## Usar a assistência

As duas opções são independentes. **Orientar posição do ponteiro** controla o tom contínuo e os avisos de borda. **Identificar elementos por som** controla os sinais de botões, links, campos e imagens. Ao desmarcar uma opção, a outra continua funcionando. O atalho global pausa ambas e retoma a seleção anterior; se ambas estiverem desmarcadas, ativa as duas. A seleção de orientação é persistida no campo existente do banco; a seleção de identificação e a pausa global valem durante a sessão.

A janela usa alto contraste, letras de 18 pontos, caixas de seleção ampliadas e foco amarelo. Use Alt+O para orientação, Alt+E para identificação e Alt+A para configurar o atalho. A interface é mantida em Java Swing diretamente no arquivo da tela.


- `Ctrl + Alt + A` ativa ou pausa a assistência. Em **Configurar atalho**, você pode trocar a letra.
- A orientação usa um som contínuo e suave enquanto o ponteiro se move. O áudio acompanha esquerda, direita e altura por filtros binaurais, com 1200 Hz no topo e 400 Hz na base. Quando o ponteiro permanece imóvel por 200 ms, a orientação termina suavemente. Use fones estéreo para avaliar a direção e a altura, cuja percepção varia entre ouvintes e dispositivos.
- Ao tentar mover o mouse além da borda externa de uma tela, três pulsos curtos avisam o limite. A mudança de uma tela para outra não gera o aviso. Esse recurso usa o movimento bruto do mouse no Windows.
- Os sinais de elemento acompanham a posição horizontal e vertical do ponteiro. Botões, links e ícones acionáveis usam um toque curto de 60 ms. Campos de texto usam dois toques suaves de 35 ms com intervalo de 45 ms. Imagens sem ação usam um acorde suave de 140 ms, emitido uma vez. Os sons de botão, link e campo se repetem enquanto o ponteiro permanece sobre o elemento, a cada 720 ms à esquerda, 500 ms no centro e 280 ms à direita. Ao sair, volta a orientação.
- Use `Tab` e `Shift+Tab` para navegar na janela e as setas para ajustar **Volume dos sinais**. A voz é configurada no leitor de tela. Para uso conjunto no Windows, verifique o Java Access Bridge no JDK da aplicação.
- A assistência dá prioridade às sessões de áudio reconhecidas do NVDA e do JAWS. Ao detectar fala, interrompe seus próprios pulsos e retoma os avisos na pausa. A compatibilidade auditiva depende de verificar o leitor com o sintetizador e o dispositivo usados na prática.

## Banco de dados

### No computador já configurado

**Iniciar-banco.cmd** usa a tarefa existente `AcessibilidadeDigital-PostgreSQL5434`. Se a tarefa estiver indisponível, tenta iniciar a pasta de dados local do assistente. Se a porta já estiver respondendo, o arquivo só informa que o serviço está pronto. **Iniciar.cmd** faz essa etapa automaticamente para a configuração padrão.

| Parâmetro | Valor padrão |
| --- | --- |
| Endereço | `localhost` |
| Porta | `5434` |
| Banco | `acessibilidade_db` |
| Usuário | `app_acessibilidade` |

A senha fica em `DB_PASSWORD` no ambiente do processo ou no arquivo do PostgreSQL `%APPDATA%\postgresql\pgpass.conf`. O formato do arquivo é `host:porta:banco:usuario:senha`. Use `localhost` no campo de host para a conexão padrão. Configure a senha antes de rodar a verificação ou abrir o assistente. Sem conexão com o banco, a interface avisa que as alterações valem até fechar o assistente.

### Primeira configuração em outro computador

Instale o PostgreSQL 17 e inicie seu serviço. Se for dedicar a instância ao assistente, configure a porta `5434` na instalação. Com a instância respondendo e a partir da raiz do projeto, execute os comandos abaixo uma vez. O primeiro pede uma senha para o usuário do aplicativo e os comandos administrativos podem pedir a senha do usuário `postgres`. Se o banco e o usuário já existirem, vá direto à aplicação do esquema.

```powershell
$pg = 'C:\Program Files\PostgreSQL\17\bin'
& "$pg\createuser.exe" -h localhost -p 5434 -U postgres --pwprompt app_acessibilidade
& "$pg\createdb.exe" -h localhost -p 5434 -U postgres -O app_acessibilidade acessibilidade_db
& "$pg\psql.exe" -h localhost -p 5434 -U app_acessibilidade -d acessibilidade_db -v ON_ERROR_STOP=1 -f .\database\schema.sql
.\Iniciar.cmd --verificar-banco
```

Se usar outra instância ou porta, ajuste os comandos acima e configure `DB_URL` e `DB_USER` no terminal antes de abrir o assistente. Por exemplo, para usar a porta `5432`:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/acessibilidade_db'
$env:DB_USER = 'app_acessibilidade'
.\Iniciar.cmd
```

Com `DB_URL` explícita, inicie essa instância diretamente pelo seu serviço. Use `Get-Service *postgres*` para descobrir o nome no Windows e, se estiver parado, use `Start-Service -Name <nome-do-servico>` em um PowerShell de administrador. Se o PostgreSQL estiver em uma pasta diferente, defina `PG_BIN` com o caminho da pasta `bin` para o iniciador local.

## Solução de problemas

| Mensagem ou sintoma | O que conferir |
| --- | --- |
| JDK 21 não encontrado | A variável `JAVA_HOME` deve apontar para a pasta do JDK 21 que contém `bin\javac.exe`. |
| Porta 5434 sem resposta | Execute `.\Iniciar-banco.cmd`. Se faltar a pasta de dados local, siga **Primeira configuração em outro computador**. |
| Erro de autenticação | Confira usuário, porta e senha em `pgpass.conf` ou `DB_PASSWORD`. |
| Faltam tabelas | Aplique `database/schema.sql` ao banco correto e execute `.\Iniciar.cmd --verificar-banco`. |
| Som não sai | Confira a saída de áudio do Windows, o volume na janela e as duas caixas da assistência. |

## Testes

Execute `.\mvnw.cmd clean verify` na pasta `digital_acess_project`. A suíte verifica os cálculos de som, o silêncio por imobilidade, as transições de estado, o aviso por elemento, as propriedades acessíveis do formulário e o registro de atalhos no Windows. Os testes de desktop requerem uma sessão gráfica.

Para incluir PostgreSQL, aplique `database/schema.sql` em um banco **descartável e vazio**, com nome começando por `acessibilidade_teste_`. Aponte as variáveis desse processo para o banco de teste e execute `.\mvnw.cmd "-Dteste.postgres=true" verify`. A validação com NVDA ou JAWS também requer ouvir os sinais junto com a fala do leitor durante o uso real.

No Windows com PostgreSQL 17 instalado, execute `powershell -File .\scripts\banco-descartavel.ps1` na raiz do projeto. O script cria uma instância temporária em `127.0.0.1:55434`, instala o esquema, executa os testes com JDK 21 e remove a instância ao terminar. Para usar a aplicação nessa base temporária, passe `-Modo Aplicacao`; a base existe até fechar o programa. A base principal em `localhost:5434` não é modificada.

A identificação de controles externos usa a árvore de acessibilidade do Windows. Aplicativos que não expõem controles por UI Automation ou janelas elevadas/protegidas podem não ser identificados. O aplicativo não instala uma permissão global no sistema; essa limitação exige suporte do aplicativo externo ou uma distribuição assinada com `uiAccess` para janelas elevadas.

## Créditos de áudio

Os filtros binaurais usam um subconjunto das medições de Bill Gardner e Keith Martin, *HRTF Measurements of a KEMAR Dummy-Head Microphone*, MIT Media Lab, 1994, relatório técnico nº 280. [Medições e condições de uso](https://sound.media.mit.edu/resources/KEMAR.html).


## Leitor de tela nesta máquina

A cópia funcional encontrada para a validação é `%LOCALAPPDATA%\AcessibilidadeDigital\NVDA-portatil\nvda.exe`. Abra esse caminho pelo Executar do Windows (Win+R). A cópia de `C:\Program Files\NVDA` está incompleta. No NVDA, o menu Ferramentas → Visualizador de fala mostra em texto os anúncios. A leitura da janela Swing depende da Java Access Bridge do JDK usado pela aplicação.


## Instruções acessíveis e som suave

O título da janela informa **F1: instruções**. Pressione F1 ou escolha **Como usar (F1)** para consultar a explicação. Use as setas para ler o texto com o leitor de tela, Tab para acessar os exemplos de botão/link, campo e imagem, e Esc para voltar. Os exemplos respeitam o volume escolhido; com volume zero ficam silenciosos. Durante a ajuda a navegação sonora pausa, preservando suas opções.

Foi escolhida a apresentação pelo título e pela ajuda acessível, evitando uma voz própria automática que concorra com NVDA ou JAWS. O NVDA confirmou em log o nome do aplicativo seguido de F1 e a abertura da ajuda. O JAWS ainda requer validação nesta versão.

A orientação agora usa uma senoide mais discreta, sem a parcela de ruído agudo do som anterior, com entrada e saída de 30 ms. Mantém a faixa de 400 a 1200 Hz e o posicionamento espacial. O conforto prolongado e a percepção de altura precisam de avaliação com fones.

O detector consulta nome e papel original quando disponíveis. Esses dados permanecem em memória; a aplicação continua emitindo sinais, e a leitura dos nomes fica a cargo do leitor de tela. Um nome atualizado do mesmo controle não reinicia seu ciclo de pulsos.


## Reconhecimento no menu Iniciar

Nesta revisão, o auxiliar reconheceu os ícones e rótulos de Paint, Configurações e VS Code com a mesma identidade por item. A consulta usa UI Automation nativa do Windows, com coordenadas físicas e alternativa para interfaces antigas. O acionador de pesquisa foi identificado como botão, de acordo com o tipo que o Windows fornece. Áreas vazias dentro do menu permaneceram neutras nos pontos verificados. A cobertura pode variar conforme o aplicativo e a versão do Windows.
