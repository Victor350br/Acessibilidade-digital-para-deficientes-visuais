# Arquitetura técnica: Sonar Mouse

Este documento descreve como o Sonar Mouse funciona por dentro: a organização em
threads, os algoritmos de detecção e de som, e as decisões de projeto.

---

## 1. Visão geral

O programa é um único executável, sem janela, organizado em **quatro threads**
que se comunicam por memória compartilhada (`Arc`, `Mutex`, atômicos) e por
canal (`mpsc`).

```
                ┌───────────────────────────────┐
                │  Thread de VARREDURA (UIA)    │  a cada 300 ms
                │  - janela sob o mouse         │
                │  - janela em foco             │
                │  -> lista de elementos        │
                │     (retângulo, nome, tipo)   │
                └──────────────┬────────────────┘
                               │ Arc<Mutex<Vec<Elemento>>>
                               ▼
┌──────────────┐     ┌───────────────────────────────┐     ┌────────────────────┐
│  Teclado     │────▶│  Thread PRINCIPAL             │────▶│  Thread de VOZ     │
│  (atalhos)   │     │  a cada 20 ms:                │ mpsc│  (SAPI ISpVoice)   │
└──────────────┘     │  - posição do mouse           │     │  fala nome e tipo  │
                     │  - distância e direção        │     └────────────────────┘
                     │  - elemento sob o mouse       │
                     └──────────────┬────────────────┘
                                    │ Controle (atômicos: volume, freq, pulso, pan)
                                    ▼
                     ┌───────────────────────────────┐
                     │  Thread de ÁUDIO (rodio/cpal) │  44 100 amostras/s, estéreo
                     │  - síntese dos "tocs"         │
                     │  - espacialização 3D          │
                     └───────────────────────────────┘
```

| Thread | Responsabilidade | Frequência |
|---|---|---|
| Principal | Lê mouse e teclado, calcula distância/direção, decide o som e a fala | 50 Hz (20 ms) |
| Varredura | Consulta a UI Automation e atualiza a lista de elementos clicáveis | ~3 Hz (300 ms + tempo da consulta) |
| Voz | Recebe textos por canal e fala com SAPI, interrompendo a frase anterior | Por evento |
| Áudio | Gera as amostras sonoras em tempo real (criada pelo `rodio`) | 44,1 kHz |

**Por que separar?** A consulta à UI Automation pode levar de dezenas de
milissegundos a mais de um segundo em páginas grandes. Se ela rodasse junto com a
leitura do mouse, o som "travaria". Separada, a resposta ao movimento do mouse é
sempre imediata e usa a lista mais recente disponível.

---

## 2. Detecção de elementos clicáveis (UI Automation)

Arquivo: `src/main.rs`, função `varredura`.

### 2.1 Por que UI Automation
A **Microsoft UI Automation (UIA)** é a mesma API usada por leitores de tela. Ela
expõe a árvore de elementos de qualquer janela, com posição, nome, tipo e estado.
Navegadores modernos (Chrome, Edge, Firefox) traduzem o HTML da página para essa
árvore. Por isso uma única técnica funciona em sites e em aplicativos.

### 2.2 Quais janelas são varridas
A cada ciclo, até duas janelas:
1. A **janela sob o ponteiro** (`WindowFromPoint`, subindo até a raiz com
   `GetAncestor(GA_ROOT)`).
2. A **janela em primeiro plano** (`GetForegroundWindow`), se for diferente.

Isso cobre tanto o caso "estou explorando a janela ativa" quanto "passei o mouse
por cima de outra janela, da barra de tarefas ou da área de trabalho".

### 2.3 O que é considerado clicável
Um elemento entra na lista quando atende a **todas** estas condições:

- **(a)** suporta o padrão *Invoke* (`IsInvokePatternAvailable`) **ou** é de um
  destes tipos: botão, hyperlink, item de menu, caixa de seleção, botão de opção,
  caixa de combinação, aba, botão dividido, item de lista, item de árvore, campo
  de edição, controle deslizante;
- **(b)** está visível na tela (`IsOffscreen = false`);
- **(c)** está habilitado (`IsEnabled = true`);
- **(d)** tem retângulo com largura e altura positivas.

### 2.4 Desempenho: cache request
A busca usa `FindAllBuildCache` com um **cache request** que já traz, em uma única
ida e volta entre processos, as três propriedades necessárias:

- `BoundingRectangle`: posição na tela
- `Name`: nome acessível (texto do botão, `aria-label`, etc.)
- `LocalizedControlType`: tipo no idioma do sistema ("botão", "link"...)

Sem o cache, cada propriedade de cada elemento seria uma chamada entre processos,
dezenas de vezes mais lenta.

### 2.5 Descrição falada
O texto falado é montado assim:

| Nome | Tipo | Texto falado |
|---|---|---|
| "Pesquisar" | "botão" | "Pesquisar, botão" |
| "Pesquisar" | (vazio) | "Pesquisar" |
| (vazio) | "botão" | "botão sem nome" |
| (vazio) | (vazio) | "elemento sem nome" |

---

## 3. Cálculo de distância e direção

Arquivo: `src/main.rs`, funções `distancia`, `area` e o laço em `main`.

### 3.1 Distância ponto-retângulo
A distância é medida até a **borda** do elemento, não até o centro. Isso é mais
fiel à experiência: em um botão largo, o que importa é quando o ponteiro vai
encostar nele.

```
dx = max(esquerda - x, 0, x - direita)
dy = max(topo - y, 0, y - base)
d  = √(dx² + dy²)        // d = 0 quando o ponteiro está dentro
```

### 3.2 Direção
Para o elemento mais próximo, calcula-se o **ponto mais próximo** do retângulo
(limitando x e y às bordas) e o vetor unitário até ele:

```
px = clamp(x, esquerda, direita)
py = clamp(y, topo, base)
direção = ((px - x) / d, (py - y) / d)    // componentes entre -1 e 1
```

- `direção.x` → panorâmica estéreo (-1 = esquerda, +1 = direita)
- `direção.y` → altura do som (negativo = acima = mais agudo)

### 3.3 Elemento sob o ponteiro
Quando o ponteiro está dentro de vários retângulos (ex.: link dentro de um item de
lista), escolhe-se o de **menor área**, que é o mais interno e, normalmente, o que
recebe o clique.

---

## 4. Síntese sonora

Arquivo: `src/main.rs`, `struct Tom` e `impl Iterator for Tom`.

O som é **gerado matematicamente**, amostra por amostra; não há arquivos de áudio.

### 4.1 Comunicação com a thread de áudio
A thread principal escreve os parâmetros desejados em `Controle`, que usa
`AtomicU32` (com `f32::to_bits`) em vez de `Mutex`. Assim a thread de áudio
**nunca bloqueia**, requisito essencial para evitar falhas e estalos no som.

| Campo | Significado |
|---|---|
| `volume` | Volume alvo (0 a `VOLUME_MAX`) |
| `freq` | Frequência do tom em Hz |
| `pulso_hz` | "Tocs" por segundo (0 = tom contínuo, usado nos sinais de início/fim) |
| `pan` | Posição estéreo (-1 a 1) |

Todos os parâmetros são **suavizados** exponencialmente dentro da thread de áudio
(constante de tempo de ~10 ms), evitando cliques quando mudam de repente.

### 4.2 O "toc"
Cada "toc" é um pequeno impulso com:
- **ataque** de ~1 ms (subida rápida, sem estalo);
- **decaimento exponencial** com constante `DECAIMENTO_TOC` (70 ms), como uma
  gota ou uma nota de marimba;
- **timbre** de seno + 20% do segundo harmônico, arredondado e menos estridente
  que um seno puro ou uma onda quadrada.

```
onda(t) = sen(2πft) + 0,2 · sen(4πft)
saída   = onda · volume · envelope
```

### 4.3 Mapeamento proximidade → som

Com `perto = 1 - d / ALCANCE_PX` (0 = no limite do alcance, 1 = encostado):

| Parâmetro | Fórmula | Faixa |
|---|---|---|
| Volume | `VOLUME_MAX · (0,25 + 0,75 · perto²)` | 25% a 100% do máximo |
| Ritmo | `1,5 + 6,5 · perto` | 1,5 a 8 "tocs"/s |
| Altura | `FREQ_TOC · 2^(-direção.y · 0,5)` | ±½ oitava (≈ 367 a 735 Hz) |

O volume cresce de forma **quadrática**, então a diferença é mais perceptível
nos últimos pixels, onde a precisão importa mais.

Em cima do elemento o volume vai a **zero**, para a voz ser ouvida com clareza.

### 4.4 Espacialização 3D (estéreo binaural simplificado)

Para simular um som vindo de um lado, usam-se três pistas que o cérebro usa na
vida real:

| Pista | Técnica | Implementação |
|---|---|---|
| **Diferença de intensidade** (ILD) | Panorâmica de potência constante | `ganho_esq = cos(θ)`, `ganho_dir = sen(θ)`, com `θ = (pan + 1) · π/4` |
| **Diferença de tempo** (ITD) | O ouvido distante recebe o som atrasado | Buffer circular de 64 amostras, atraso de até 26 amostras (~0,6 ms) |
| **Sombra da cabeça** | O ouvido distante recebe menos agudos | Filtro passa-baixa de um polo, mais forte conforme `|pan|` |

A saída é estéreo **intercalada** (E, D, E, D...), que é o formato esperado pelo
`rodio` quando `channels() = 2`.

---

## 5. Voz

Arquivo: `src/main.rs`, função `voz`.

- Usa **SAPI 5** (`ISpVoice`), presente em todo Windows, com a voz padrão do
  sistema (Microsoft Maria em pt-BR).
- Fala com as flags `SPF_ASYNC | SPF_PURGEBEFORESPEAK`: **não bloqueia** e
  **interrompe** a frase anterior. Ao mover o mouse rápido por vários botões, só
  o último é falado e as falas não se acumulam.
- A fala acontece apenas quando o elemento sob o ponteiro **muda**, ou quando o
  usuário pressiona `Ctrl+Alt+R`.

---

## 6. Atalhos de teclado

Lidos por *polling* com `GetAsyncKeyState` no laço principal, com detecção de
borda (só reage ao pressionar, não enquanto a tecla está segurada). Essa
abordagem foi escolhida por ser simples e não exigir janela nem fila de mensagens.

---

## 7. Decisões de projeto

| Decisão | Alternativa descartada | Motivo |
|---|---|---|
| Rust | C#, Python | Executável nativo único, sem runtime, baixo consumo, segurança de memória com threads |
| UI Automation | OCR / visão computacional | Precisa, rápida, traz nome e tipo; OCR não sabe o que é clicável |
| Varrer a árvore periodicamente | `ElementFromPoint` a cada movimento | Para tocar som **antes** de chegar no elemento é preciso conhecer os vizinhos, não só o que está sob o ponteiro |
| Som sintetizado | Arquivos WAV | Permite variar volume, ritmo, altura e posição continuamente |
| "Tocs" com decaimento | Bipe liga/desliga, tom contínuo | Nos testes internos, o bipe agudo e o tom contínuo foram considerados cansativos e incômodos |
| Reescrita em Rust | Evoluir a versão Java | A versão Java (`java.awt`) só lia a posição do mouse; não tinha acesso à UI Automation para saber onde estão os botões |
| Silêncio em cima do elemento | Tom contínuo | Deixa a voz clara |
| Sem interface gráfica | Janela de configuração | O público-alvo não enxerga a tela; uma janela roubaria o foco do leitor de tela |
| DPI *per-monitor aware* | Padrão do sistema | Em telas com escala (125%, 150%), mouse e retângulos ficariam desalinhados |

---

## 8. Dependências

| Crate | Versão | Para quê |
|---|---|---|
| `windows` | 0.58 | Bindings oficiais da Microsoft para Win32/COM |
| `rodio` | 0.19 (sem recursos padrão) | Saída de áudio; decodificadores desativados porque não lemos arquivos |
| `winresource` | 0.1 (só na compilação) | Usado pelo `build.rs` para embutir `assets/icone.ico` e as informações de versão no `.exe` |

Recursos (`features`) habilitados no crate `windows`: `Win32_Foundation`,
`Win32_Media_Speech`, `Win32_System_Com`, `Win32_System_Variant`,
`Win32_UI_Accessibility`, `Win32_UI_HiDpi`, `Win32_UI_Input_KeyboardAndMouse`,
`Win32_UI_WindowsAndMessaging`.

Perfil `release`: `opt-level = 3`, `lto = true`, `strip = true`, o que resulta
num executável de ~500 KB.
