# Manual do usuário: Sonar Mouse

O Sonar Mouse ajuda você a encontrar botões, links e outros itens clicáveis na
tela **usando o som**. Ele funciona em qualquer programa do Windows, inclusive
navegadores de internet.

Este manual foi escrito para ser lido com leitor de tela.

---

## Antes de começar

- Use **fones de ouvido**. Com eles você percebe de que lado está o botão.
- Se você usa NVDA, JAWS ou Narrador, **desligue o rastreamento do mouse** no seu
  leitor de tela, para as vozes não falarem ao mesmo tempo. No NVDA: menu NVDA,
  Preferências, Configurações, categoria Mouse, desmarque "Ativar rastreamento do
  mouse".

## Abrir o programa

Baixe o arquivo `SonarMouse.exe` na página de Releases do projeto no GitHub e
abra-o. Se o Windows mostrar "O Windows protegeu o computador", ative "Mais
informações" e depois "Executar assim mesmo". O programa não abre nenhuma janela. Você vai
ouvir **três notas subindo** e a voz dizendo **"Sonar ativado"**. Isso confirma
que ele está funcionando.

## Como usar

Mova o mouse devagar pela tela e preste atenção ao som.

1. **Silêncio:** não há nada clicável por perto.
2. **"Tocs" fracos e lentos:** há algo clicável a uma certa distância.
3. **Para que lado ir:**
   - o som vem do **ouvido direito**: o item está **à direita**;
   - o som vem do **ouvido esquerdo**: o item está **à esquerda**;
   - o som fica **mais agudo** (fino): o item está **acima**;
   - o som fica **mais grave** (grosso): o item está **abaixo**.
4. **"Tocs" mais fortes e mais rápidos:** você está chegando perto.
5. **O som para e a voz fala**, por exemplo "Enviar, botão": você está em cima do
   item. Basta clicar.

Dica: se a voz falar algo que não é o que você procura, continue movendo. O
programa avisa cada item novo em que você entrar.

## Teclas de atalho

| Teclas | O que faz |
|---|---|
| `Ctrl` + `Alt` + `R` | Repete o nome do item que está sob o mouse. Se não houver nenhum, diz "nada clicável aqui" |
| `Ctrl` + `Alt` + `P` | Pausa o sonar (duas notas descendo e "Sonar pausado"). Aperte de novo para retomar (duas notas subindo e "Sonar ativado") |
| `Ctrl` + `Alt` + `Q` | Fecha o programa (três notas descendo e "Sonar encerrado") |

## Abrir automaticamente com o Windows

1. Pressione `Windows` + `R`.
2. Digite `shell:startup` e pressione `Enter`. Abre a pasta Inicializar.
3. Copie para essa pasta um atalho do arquivo `SonarMouse.exe`.

Na próxima vez que você ligar o computador, o sonar começa sozinho.

## Problemas comuns

| Problema | O que fazer |
|---|---|
| Não ouço nada ao abrir | Verifique se o volume do Windows não está no mudo e se os fones estão conectados |
| Ouço os "tocs", mas não a voz | Verifique se há uma voz instalada em Configurações, Hora e idioma, Fala |
| Duas vozes falando ao mesmo tempo | Desligue o rastreamento do mouse no seu leitor de tela (veja "Antes de começar") |
| Um programa não faz som nenhum | Alguns programas e jogos não informam ao Windows onde estão seus botões; nesses o sonar não funciona |
| O som demora a atualizar depois de rolar uma página | Em páginas muito grandes a atualização pode levar até um segundo; espere um instante |
| Não sei se o programa está aberto | Pressione `Ctrl` + `Alt` + `R`: se ele estiver aberto, a voz responde |
