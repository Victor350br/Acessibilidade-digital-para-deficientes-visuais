# Roteiro de testes: Sonar Mouse

Testes manuais para validar o funcionamento antes de cada entrega. Execute com
**fones de ouvido** e a versão release (`target\release\sonar_mouse.exe`).

Marque cada item como ✅ (passou), ❌ (falhou) ou ➖ (não se aplica) e anote
observações.

## Ambiente

| Item | Valor |
|---|---|
| Data | |
| Versão do Windows | |
| Escala da tela (100%, 125%...) | |
| Navegador e versão | |
| Leitor de tela (se houver) | |
| Testador(a) | |

## 1. Inicialização e encerramento

| # | Passo | Resultado esperado | Status |
|---|---|---|---|
| 1.1 | Abrir `sonar_mouse.exe` | 3 notas subindo + "Sonar ativado"; nenhuma janela aparece | |
| 1.2 | `Ctrl+Alt+Q` | "Sonar encerrado" + 3 notas descendo; processo some do Gerenciador de Tarefas | |

## 2. Proximidade

| # | Passo | Resultado esperado | Status |
|---|---|---|---|
| 2.1 | Mouse numa área vazia, longe de qualquer botão | Silêncio | |
| 2.2 | Aproximar lentamente de um botão | "Tocs" começam fracos e lentos, ficam mais altos e rápidos | |
| 2.3 | Afastar o mouse | Som diminui até sumir | |

## 3. Direção (som 3D)

| # | Passo | Resultado esperado | Status |
|---|---|---|---|
| 3.1 | Botão à direita do mouse | Som predominante no ouvido direito | |
| 3.2 | Botão à esquerda do mouse | Som predominante no ouvido esquerdo | |
| 3.3 | Botão acima do mouse | Som mais agudo | |
| 3.4 | Botão abaixo do mouse | Som mais grave | |
| 3.5 | Mover o mouse em volta de um botão | Som "gira" de forma contínua, sem estalos | |

## 4. Voz

| # | Passo | Resultado esperado | Status |
|---|---|---|---|
| 4.1 | Parar em cima de um botão com texto | Som para; voz fala "nome, botão" | |
| 4.2 | Parar em cima de um link num site | Voz fala "texto do link, link" | |
| 4.3 | Passar rápido por vários botões | Só o último é falado; falas não se acumulam | |
| 4.4 | `Ctrl+Alt+R` em cima de um botão | Repete o nome | |
| 4.5 | `Ctrl+Alt+R` numa área vazia | "nada clicável aqui" | |
| 4.6 | Botão só com ícone (sem texto) | Fala o rótulo acessível ou "botão sem nome" | |

## 5. Pausa

| # | Passo | Resultado esperado | Status |
|---|---|---|---|
| 5.1 | `Ctrl+Alt+P` | 2 notas descendo + "Sonar pausado"; mouse não gera mais som | |
| 5.2 | `Ctrl+Alt+P` de novo | 2 notas subindo + "Sonar ativado"; som volta | |

## 6. Compatibilidade

| # | Programa | O que testar | Status |
|---|---|---|---|
| 6.1 | Google Chrome | Links e botões de um site (ex.: página de busca) | |
| 6.2 | Microsoft Edge | Idem | |
| 6.3 | Firefox | Idem | |
| 6.4 | Explorador de Arquivos | Botões da barra, pastas, itens da lista | |
| 6.5 | Bloco de Notas | Menus Arquivo/Editar, botões da janela | |
| 6.6 | Barra de tarefas | Botão Iniciar e ícones fixados | |
| 6.7 | Área de trabalho | Ícones | |
| 6.8 | Tela com escala 125% ou 150% | Som e voz alinhados com a posição real dos botões | |

## 7. Desempenho

| # | Passo | Resultado esperado | Status |
|---|---|---|---|
| 7.1 | Gerenciador de Tarefas com o sonar aberto | CPU baixa (< 5%) e memória < 30 MB | |
| 7.2 | Página web grande (ex.: notícia longa) e rolar | Lista atualiza em até ~1 s; som não trava | |
| 7.3 | Deixar ligado 30 minutos | Sem travamentos, sem aumento contínuo de memória | |

## 8. Convivência com leitor de tela

| # | Passo | Resultado esperado | Status |
|---|---|---|---|
| 8.1 | NVDA ligado, rastreamento do mouse desligado | Navegação por teclado do NVDA continua normal | |
| 8.2 | NVDA ligado, rastreamento do mouse ligado | (Esperado) vozes sobrepostas; documentado no manual | |

## Observações e defeitos encontrados

| # do teste | Descrição | Gravidade |
|---|---|---|
| | | |
