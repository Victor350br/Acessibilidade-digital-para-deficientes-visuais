<p align="center">
  <img src="assets/icone.png" width="128" alt="Ícone do Sonar Mouse: cursor de mouse com ondas de sonar">
</p>

<h1 align="center">Sonar Mouse</h1>

<p align="center">
  <b>Acessibilidade digital para deficientes visuais</b><br>
  Um "sonar" para o ponteiro do mouse: encontre e identifique botões, links e
  outros elementos clicáveis em qualquer programa do Windows usando som 3D e voz.
</p>

<p align="center">
  <a href="../../releases/latest"><b>⬇️ Baixar a última versão</b></a>
</p>

---

## Sumário
1. [Sobre o projeto](#sobre-o-projeto)
2. [Origem: a entrevista](#origem-a-entrevista)
3. [Como funciona](#como-funciona)
4. [Baixar e usar](#baixar-e-usar)
5. [Atalhos de teclado](#atalhos-de-teclado)
6. [Compilar a partir do código](#compilar-a-partir-do-código)
7. [Configuração](#configuração)
8. [Tecnologias](#tecnologias)
9. [Estrutura do repositório](#estrutura-do-repositório)
10. [Limitações conhecidas](#limitações-conhecidas)
11. [Próximos passos](#próximos-passos)
12. [Equipe](#equipe)

---

## Sobre o projeto

O intuito é desenvolver uma alternativa para determinadas limitações de algumas
tecnologias assistivas, como: interpretação de tabelas complexas, leitura de
caracteres especiais, tradução de texto em braille e vice-versa, etc.

A primeira ferramenta do projeto é o **Sonar Mouse**. Ele resolve um problema
concreto: **botões e links que o leitor de tela não alcança pelo teclado** e
que, com o mouse, são quase impossíveis de achar sem enxergar.

O Sonar Mouse roda em segundo plano e transforma a tela em uma paisagem sonora:

- ao **aproximar** o ponteiro de algo clicável, tocam "tocs" suaves que ficam
  **mais altos e mais frequentes** conforme chega perto;
- o som é **3D**: em fones de ouvido, vem do **lado** onde o elemento está e fica
  **mais agudo** se ele estiver acima e **mais grave** se estiver abaixo;
- ao **chegar em cima**, o som para e a voz do Windows fala o **nome e o tipo** do
  elemento, por exemplo *"Acessar, botão"*.

## Origem: a entrevista

Os requisitos vieram da [entrevista](Entrevista%20-%20Projeto%20de%20Sistema%20para%20acessibilidade%20digital%20para%20deficientes%20visuais%20-%202026_08_20%2019_20%20GMT-03_00%20-%20Transcript.pdf)
com **Francisco Fernandes**, professor cego e usuário de NVDA, JAWS e DOSVOX,
realizada em 20/08/2026. Pontos que guiaram o projeto:

| O que foi relatado | Como o Sonar Mouse responde |
|---|---|
| No sistema da escola, o botão **"Acessar"** não era alcançável pelo teclado; ele precisava procurá-lo com o mouse, e demorava muito | O sonar indica a direção e a distância do botão mais próximo e fala o nome ao chegar nele |
| Já usa o rastreamento sonoro do mouse e percebe **direita/esquerda e cima/baixo pelo som** | Som 3D: lado do fone para esquerda/direita e altura do som para cima/baixo |
| Pediu um **som que avise quando o mouse chega no elemento certo** e sugeriu um "repertório sonoro" | Mudança de som ao se aproximar e silêncio com voz ao chegar; sons diferentes por tipo estão nos próximos passos |
| Botões existem, mas "para o leitor não existem" (imagens, botões sem texto) | Detecção pela API de acessibilidade do Windows, independente do foco do teclado |
| *"Façam simples e façam bem feito"* | Uma ferramenta só, um executável de ~500 KB, sem instalação e sem janela |

## Como funciona

| Situação | O que se ouve |
|---|---|
| Nada clicável a menos de 200 px | Silêncio |
| Algo clicável se aproximando | "Tocs" suaves, de 1,5 a 8 por segundo, ficando mais altos |
| Elemento à **direita** / **esquerda** | O som vem do ouvido direito / esquerdo |
| Elemento **acima** / **abaixo** | "Toc" mais agudo / mais grave |
| Ponteiro **em cima** do elemento | Silêncio e a voz fala o nome |
| Programa iniciou / encerrou | 3 notas subindo + "Sonar ativado" / 3 notas descendo + "Sonar encerrado" |

> Use **fones de ouvido** para perceber a direção esquerda/direita.

Os detalhes técnicos estão em [docs/ARQUITETURA.md](docs/ARQUITETURA.md).

## Baixar e usar

1. Acesse a página de [**Releases**](../../releases/latest) e baixe o
   `SonarMouse.exe`, ou o `.zip`, que inclui o manual.
2. Abra o `SonarMouse.exe`. Não abre janela: você ouve três notas subindo e
   "Sonar ativado".
3. Mova o mouse e siga o som.

> O Windows pode mostrar o aviso **"O Windows protegeu o computador"**, porque o
> executável não tem assinatura digital. Clique em **Mais informações** e depois
> em **Executar assim mesmo**.

Guia completo para a pessoa usuária: [docs/MANUAL_DO_USUARIO.md](docs/MANUAL_DO_USUARIO.md).

**Requisitos:** Windows 10 ou 11 (64 bits). Uma voz em português já vem
instalada no Windows em português (Microsoft Maria).

## Atalhos de teclado

| Atalho | Ação |
|---|---|
| `Ctrl` + `Alt` + `P` | Pausar / retomar o sonar |
| `Ctrl` + `Alt` + `R` | Repetir o nome do elemento sob o mouse |
| `Ctrl` + `Alt` + `Q` | Encerrar o programa |

## Compilar a partir do código

### Requisitos
- [Rust](https://rustup.rs) (toolchain `stable-x86_64-pc-windows-msvc`)
- Visual Studio Build Tools 2022 com **"Desenvolvimento para desktop com C++"**

```bash
winget install --id Rustlang.Rustup -e
```
```bash
winget install --id Microsoft.VisualStudio.2022.BuildTools -e --override "--wait --passive --add Microsoft.VisualStudio.Workload.VCTools --includeRecommended"
```
> Depois de instalar, feche e abra o terminal (e o VS Code, se for o caso).

### Compilar e executar
```bash
cargo build --release
```
```bash
.\target\release\sonar_mouse.exe
```
Com `cargo run`, a versão de depuração abre um console e mostra quantos
elementos clicáveis foram encontrados a cada varredura.

## Configuração

Os parâmetros ficam como constantes no topo de [`src/main.rs`](src/main.rs).
Depois de alterar, recompile.

| Constante | Padrão | Efeito |
|---|---|---|
| `ALCANCE_PX` | `200.0` | Distância (px) em que o som começa |
| `VOLUME_MAX` | `0.05` | Volume máximo dos "tocs" (0.0 a 1.0) |
| `FREQ_TOC` | `520.0` | Altura base do "toc" em Hz (menor = mais grave) |
| `DECAIMENTO_TOC` | `0.07` | Duração de cada "toc" em segundos |
| `VELOCIDADE_VOZ` | `2` | Velocidade da fala (-10 a 10) |
| `ATRASO_MAX_AMOSTRAS` | `26.0` | Atraso máximo entre os ouvidos no som 3D (~0,6 ms) |
| `INTERVALO_VARREDURA` | `300 ms` | Frequência de atualização da lista de elementos |
| `INTERVALO_MOUSE` | `20 ms` | Frequência de leitura da posição do mouse |

## Tecnologias

| Tecnologia | Uso |
|---|---|
| [Rust](https://www.rust-lang.org) 2021 | Executável nativo único, rápido e seguro com várias threads |
| [`windows`](https://crates.io/crates/windows) 0.58 | Acesso às APIs do Windows |
| Microsoft UI Automation | Posição, nome e tipo dos elementos de qualquer janela (a mesma API dos leitores de tela) |
| Microsoft SAPI 5 | Síntese de voz |
| [`rodio`](https://crates.io/crates/rodio) 0.19 | Áudio em tempo real |
| [`winresource`](https://crates.io/crates/winresource) | Ícone e informações de versão no `.exe` |

## Estrutura do repositório

```
.
├── Cargo.toml / Cargo.lock   # Manifesto e versões das dependências
├── build.rs                  # Embute o ícone no executável
├── assets/
│   ├── icone.ico             # Ícone do programa
│   └── icone.png
├── src/
│   └── main.rs               # Código-fonte
├── docs/
│   ├── ARQUITETURA.md        # Threads, algoritmos e decisões de projeto
│   ├── MANUAL_DO_USUARIO.md  # Guia para a pessoa usuária final
│   └── TESTES.md             # Roteiro de testes manuais
└── Entrevista - ... .pdf     # Transcrição da entrevista com o usuário
```

> A primeira versão do projeto, em Java (classes `Beep`, `PosicaoMouse`,
> `Configuracao`, controller e tela do NetBeans), foi substituída por esta
> implementação em Rust e continua disponível no histórico do Git.

## Limitações conhecidas

- **Somente Windows.**
- Programas **sem suporte a acessibilidade** (alguns jogos e apps com interface
  desenhada manualmente) não expõem seus botões.
- Em páginas web **muito grandes**, a lista de elementos pode levar até ~1 s para
  atualizar depois de rolar a página.
- Se o **leitor de tela** estiver com o rastreamento do mouse ligado, as vozes se
  sobrepõem. Recomenda-se desligar esse rastreamento.
- Configurações exigem recompilar.

## Próximos passos

- [ ] **Repertório sonoro:** sons diferentes por tipo de elemento (botão, link,
      campo de edição, imagem), como sugerido na entrevista
- [ ] Arquivo de configuração (`config.toml`) para ajustar sem recompilar
- [ ] Ícone na bandeja do sistema com menu acessível
- [ ] Atalho para levar o mouse até o elemento clicável mais próximo
- [ ] Falar pelo NVDA em vez da voz SAPI
- [ ] Testes com o Francisco e ajustes a partir do retorno dele
- [ ] Explorar as demais demandas da entrevista: tabelas complexas, formulários
      e leitura de braille virtual

## Equipe

- Antonio Andson de Oliveira Rocha
- Gabriel José Nascimento de Medeiros
- Sophia Hellen Pires da Silveira
- Victor Hugo de Oliveira
- [@JoseDaniloS](https://github.com/JoseDaniloS)

Agradecimento especial a **Francisco Fernandes**, pela entrevista e por se
propor a testar a ferramenta.
