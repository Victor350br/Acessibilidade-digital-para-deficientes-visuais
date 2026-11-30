> Estado da revisão em 29/11/2026: a transferência para este repositório passou em 26 testes com JDK 21 e PostgreSQL descartável, sem falhas, erros ou ignorados. As inspeções anteriores reconheceram dez pontos no menu Iniciar e confirmaram a ajuda F1 com NVDA. Conforto auditivo, uso físico e leitura completa com JAWS continuam exigindo avaliação manual. Os resultados abaixo são históricos e refletem versões intermediárias; use o roteiro em revisao-equipe.md para a rodada da equipe.

# Validação do assistente de acessibilidade

Conferência do PDF entregue na disciplina, páginas 3–6, 11–25, e das solicitações posteriores. Ambiente de teste Windows, Temurin JDK 21 e PostgreSQL 17.

A execução de `scripts/banco-descartavel.ps1 -Modo Testes` passou com 23 testes, zero falhas e zero ignorados na revisão de limpeza. Os testes de tela confirmaram a escala de 200% do Java 21. A suíte também consulta o Windows e verifica os controles visíveis da barra de tarefas. Os testes nas demais janelas e com leitores foram executados à parte.

| Requisito | Evidência | Validação restante |
| --- | --- | --- |
| RF01, UC-2 e UC-3. Rastrear o ponteiro, mapear X/Y e silenciar a orientação após 200 ms imóvel. | Testes cobrem extremos, monitor com origem negativa, pausa e retomada. | Conferir o percurso de navegação com uma pessoa do público-alvo. |
| RF02, UC-5. Orientação contínua, faixa de 400 a 1200 Hz, volume e estéreo. | O gerador mantém fase e estado do filtro binaural entre trechos. Os testes conferem continuidade entre trechos, 400 Hz embaixo, 1200 Hz em cima, ganho para o lado correspondente e redução gradual até o silêncio. O reforço periódico adicionado posteriormente foi removido para restaurar a orientação contínua anterior. | Verificar em fones a percepção de cima, baixo, esquerda e direita e o conforto do volume. |
| RF03, UC-4 e CA2. Identificar elementos e preservar a orientação em área neutra. | O teste automatizado reconheceu todos os controles visíveis da barra de tarefas em duas rodadas (14 de 14 e 13 de 13). Janelas externas confirmaram Fechar, Maximizar, Minimizar, Enviar, campo de mensagem, link e imagem. O auxiliar reconheceu os quatro tipos (botão, link, campo de texto e imagem) nas coordenadas reais de uma página de teste aberta no Brave. Os avisos de elemento são posicionados em estéreo, com período de 720 ms à esquerda, 500 ms no centro e 280 ms à direita. Um teste verifica os canais e a cadência. Na versão aberta, o medidor do Core Audio registrou pulsos a cerca de 630 ms sobre o botão de configuração, um trecho contínuo ao mover o ponteiro para a área neutra e silêncio ao parar. O teste mediu os picos da sessão do assistente, sem gravar o áudio. | Validar por escuta a identidade dos sons e a transição em um navegador. |
| RF04, UC-1 e CA1. Atalho global programável e mudança de estado. | Testes verificaram conflito e preservação da combinação anterior. Com Configurações do Windows em foco, a entrada automatizada de `Ctrl + Alt + A` pausou e retomou a assistência. Após reconfigurar a letra no diálogo, `Ctrl + Alt + Y` também pausou com a janela externa em foco. | Confirmar o acionamento pelo teclado físico, conforme o cenário solicitado. |
| RNF01 e CA3. Interface simples e operação por teclado. | Teste Swing verificou o ciclo de foco nos dois sentidos, sem controles ocultos, e o espaço dos controles e rótulos a 200%. A ação da seta direita alterou o volume. A Java Access Bridge expôs os nomes dos quatro controles. Na sessão real, Tab e Espaço abriram a configuração, Enter confirmou a nova letra e o foco retornou ao botão. | Avaliar a facilidade de uso com uma pessoa do público-alvo. |
| RNF02, RNF04 e HU08. Convivência com NVDA e JAWS. | O monitor Core Audio detectou fala e silêncio do NVDA 2026.3.1 e do JAWS 2027. O log de fala do NVDA confirmou os quatro controles, seus papéis e o volume de 50%. O histórico do JAWS registrou o título do assistente e a solicitação de reinício para o modo de demonstração. | Reiniciar o Windows para conferir no JAWS os anúncios dos controles. Avaliar por escuta a convivência com cada leitor. |
| RNF03. Resposta rápida. | A consulta de elementos e a reprodução executam fora da interface. A saída de áudio é preparada durante a inicialização. A fila se manteve alimentada em três ciclos de cerca de 1,65 s. Em oito movimentos na janela, sete primeiros picos ocorreram entre 61 e 64 ms após o deslocamento observado, com uma amostra de 448 ms. | Avaliar o atraso percebido em uso real e o tempo de resposta ao mudar de elemento em aplicativos externos. |
| Extremidade física. Três pulsos quando o mouse tenta sair de uma tela. | Testes verificam recebimento do layout no auxiliar, ausência de aviso sem movimento, passagem entre monitores, emissão de três pulsos, liberação da saída ao fim e cancelamento do aviso pendente. | Empurrar um mouse físico para fora das quatro bordas e conferir os três pulsos. |
| PostgreSQL local e descartável. | JDBC conectou em `localhost:5434/acessibilidade_db`. A suíte criou uma instância em `127.0.0.1:55434`, aplicou o esquema e recuperou dados em outra conexão. O teste alterou volume e rastreador pela lógica de interação Swing, fechou e reabriu a janela e confirmou os valores. O atalho configurado pelo diálogo apareceu no PostgreSQL como `alternar_assistencia\|Y`. A porta de testes deixou de escutar ao terminar. | — |
| Execução em JDK 21. | Maven compilou com `release 21` e empacotou o executável auxiliar do Windows e os recursos de áudio. | — |

## Inicialização no Windows

O comando `Iniciar.cmd` abriu a janela com o JDK 21 e recuperou a preferência de volume de 9% do PostgreSQL local. `Iniciar-banco.cmd --sem-pausa` confirmou a porta 5434. `Iniciar.cmd --verificar-banco` autenticou, abriu `acessibilidade_db` e confirmou as três tabelas do esquema. A abertura e a verificação usam o mesmo Maven Wrapper.

## Medição do som em execução

As rodadas abaixo foram realizadas antes da inclusão da cadência de orientação.

Em quatro movimentos automatizados dentro da área neutra da janela, o intervalo entre o primeiro deslocamento observado e o primeiro pico na sessão de áudio do assistente foi de 448, 63, 61 e 63 ms. O volume configurado era 9%. A primeira amostra foi mais lenta. A medição usou o medidor do Windows e não inclui a percepção pelo ouvinte.

Em nova rodada com a mesma janela e o mesmo volume, os quatro intervalos foram 64, 62, 61 e 62 ms. A primeira amostra lenta da rodada anterior não se repetiu. Na nova rodada, o medidor indicou silêncio entre 416 e 433 ms após o último deslocamento observado. Esse tempo inclui a reprodução enfileirada e o intervalo usado pelo medidor para considerar a sessão silenciosa. O rastreador começa a encerrar o sinal após 200 ms imóvel.

O PDF apresenta leitores de tela como ferramentas complementares e classifica narradores próprios, IA e Braille como ampliações a validar. PostgreSQL é opcional no documento e foi incluído por solicitação posterior.

Em uma medição isolada da saída de áudio, o buffer de 32768 bytes apresentou início audível entre 78 e 159 ms e silêncio cerca de 218 ms após o comando de encerrar. Com 24800 e 16384 bytes, o início ocorreu entre 61 e 63 ms e o silêncio entre 201 e 218 ms após o comando. Reduzir apenas o buffer Java não diminuiu a cauda observada de modo relevante. A medição foi feita em 9% de volume, com um medidor Core Audio por processo.



## Sons e menu Iniciar

Os avisos de elemento agora são sintetizados com o tom vertical de 400 a 1200 Hz e o filtro espacial KEMAR. Botão e link usam um toque de 60 ms, campo de texto dois toques dentro de 115 ms e imagem um acorde de 140 ms. O teste de áudio confirmou duração, silêncio entre os toques, término suave e posição estéreo. Os períodos de repetição continuam entre 280 e 720 ms conforme a posição horizontal.

O auxiliar do Windows foi ampliado para considerar SelectionItem e ExpandCollapse, além de Invoke e Toggle. A busca em descendentes inclui listas, grupos e grades, com limite de tempo e quantidade. O menu Iniciar foi observado aberto, mas a classificação dos ícones Paint, VS Code e Configurações ainda exige verificação direta com o detector em uma sessão que exponha esses itens à inspeção. A comparação auditiva com fones também permanece pendente.
