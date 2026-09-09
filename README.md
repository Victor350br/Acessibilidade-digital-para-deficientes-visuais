# Acessibilidade-digital-para-deficientes-visuais
O intuito é desenvolver uma alternativa para determinadas limitações de algumas tecnologias assistivas, como: interpretação de tabelas complexas, leitura de caracteres especiais, tradução de texto em braille e vice-versa, etc.

## 📂 Estrutura Inicial do Projeto

O projeto está organizado de forma a separar as responsabilidades do sistema, facilitando a manutenção e a evolução da aplicação.

### `model/`

Contém as classes responsáveis pelos dados e pelas regras relacionadas ao funcionamento do localizador sonoro.

#### `Beep.java`
Responsável pelo funcionamento do sinal sonoro do sistema. A classe armazena a frequência e o volume do beep, calcula automaticamente a frequência com base na posição vertical do mouse e gera o sinal sonoro utilizando a API de áudio do Java.

#### `Configuracao.java`
Representa as configurações do sistema. Armazena informações como volume do beep, volume da voz, ativação da localização do mouse, emissão sonora e narrador selecionado.

#### `PosicaoMouse.java`
Responsável por representar e atualizar a posição do cursor do mouse. A classe utiliza os recursos do Java para obter automaticamente as coordenadas atuais (`X` e `Y`) do mouse na tela.

#### `TesteModel.java`
Classe utilizada para testar o funcionamento do Model de forma independente da interface gráfica. Atualiza continuamente a posição do mouse, calcula a frequência correspondente e emite o sinal sonoro.

---

## 🔄 Funcionamento do Model

O funcionamento básico ocorre da seguinte forma:

1. `PosicaoMouse` obtém a posição atual do mouse.
2. A posição vertical (`Y`) é enviada para `Beep`.
3. `Beep` calcula automaticamente a frequência correspondente.
4. O sistema gera e reproduz o sinal sonoro.
5. O processo é repetido continuamente enquanto o programa estiver em execução.

### 🎵 Relação entre posição e frequência

A frequência do beep varia de acordo com a posição vertical do mouse:

- ⬆️ **Parte superior da tela:** frequência mais alta.
- ↔️ **Parte central:** frequência intermediária.
- ⬇️ **Parte inferior da tela:** frequência mais baixa.

Atualmente, a frequência varia aproximadamente entre **400 Hz e 1200 Hz**.