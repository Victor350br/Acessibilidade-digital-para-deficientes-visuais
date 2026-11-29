# Revisão e testes pela equipe

Esta branch reúne a reestruturação do assistente para revisão antes de integrar na `main`. Os resultados históricos estão em [validacao-requisitos.md](validacao-requisitos.md).

## Obter a versão

Em um clone do repositório, com as alterações pessoais já salvas, execute:

```powershell
git fetch origin
git switch --track origin/codex/reestruturacao-acessibilidade-revisao
```

Se a branch já existir localmente, use `git switch codex/reestruturacao-acessibilidade-revisao` e `git pull --ff-only`.

## Preparar e executar

Instale JDK 21 e configure `JAVA_HOME` para a pasta desse JDK. No Windows, o reconhecimento externo usa o .NET Framework 4.x. Abra um novo terminal após alterar as variáveis de ambiente. O Maven Wrapper baixa o Maven e as dependências na primeira execução.

Na raiz do repositório, dê dois cliques em `Iniciar.cmd` ou execute:

```powershell
.\Iniciar.cmd --sem-iniciar-banco
```

A interface abre sem PostgreSQL; nesse caso as preferências valem apenas durante a sessão. Para testar a persistência sem configurar o banco pessoal, instale PostgreSQL 17 em seu diretório padrão e execute:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\banco-descartavel.ps1 -Modo Testes
```

O script cria uma instância temporária na porta 55434, aplica o esquema, executa `clean verify` e encerra/remove a instância ao terminar. A autenticação sem senha é restrita à base local descartável. A porta deve estar livre.

Para experimentar a interface com esse banco temporário, troque `-Modo Testes` por `-Modo Aplicacao`. Feche a aplicação para encerrar o banco. A instalação permanente e as opções de conexão estão no [README](../README.md).

No VS Code, selecione seu JDK 21 em **Java: Configure Java Runtime**, configure `JAVA_HOME` e use F5. As tarefas versionadas usam o ambiente de cada integrante.

## Roteiro manual

| Verificação | Resultado esperado |
| --- | --- |
| Abrir, Tab e Shift+Tab | Controles legíveis, foco visível, navegação nos dois sentidos. |
| F1 e Esc | Instruções e exemplos acessíveis; ao sair, seleções e foco restaurados. |
| Orientação e identificação | Cada seleção funciona independentemente. |
| Mover e parar o mouse | Orientação contínua durante movimento; encerra após imobilidade. |
| Fones, esquerda/direita e cima/baixo | Estéreo e altura distinguíveis; avaliar conforto em uso prolongado. |
| Botão/link, campo e imagem sem ação | Toque único repetido, dois toques repetidos e acorde uma vez, respectivamente. |
| Iniciar: Paint, VS Code, Configurações | Ícone e rótulo identificados como o mesmo controle; não é necessário iniciar os aplicativos. |
| Espaço vazio e saída de controle | Área neutra, sem identificação indevida. |
| Borda externa com mouse físico | Três pulsos ao tentar ultrapassar; passagem entre monitores sem aviso indevido. |
| Ctrl+Alt+A com outro app em foco | Pausa e retomada preservando as seleções. |
| NVDA/JAWS e Java Access Bridge | Título, atalho F1, nomes, estados e instruções anunciados. |
| Banco configurado e reabertura | Volume e orientação recuperados; identificação/pausa são estados de sessão. |

Os testes automatizados não substituem a escuta humana, o uso do mouse físico ou a avaliação por pessoas cegas ou com baixa visão. A cobertura depende dos metadados de acessibilidade fornecidos por cada aplicativo.

Registre no pull request o Windows/JDK usados, leitor e versão, passos, resultado esperado e observado. Informe o teste que passou ou falhou. A integração na `main` deve ocorrer após a revisão e os testes dos integrantes.
