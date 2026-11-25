# Sistema de Acessibilidade Digital para Deficientes Visuais

Aplicação desktop em Java (arquitetura MVC) para auxiliar pessoas com deficiência visual ou baixa visão na navegação espacial pelo computador, complementando leitores de tela externos (NVDA, JAWS, Orca) com feedback sonoro contínuo e atalhos globais.

## Funcionalidades Principais

- **Localização Sonora Espacial:** Varia a frequência no eixo Y (1200 Hz no topo a 400 Hz na base) e distribui o áudio estéreo no eixo X (esquerda/direita), silenciando quando o mouse para.
- **Atalho Global:** Pressione `Ctrl + Alt + A` (configurável no botão **Configurações**) para ativar ou pausar a assistência em segundo plano.

## Pré-requisitos

- **Java JDK 21** e **Apache Maven** instalados.
- **Fones de ouvido** (para perceber o áudio estéreo).
- **Linux (Ubuntu/Debian):** Utilize uma sessão **X11 (Ubuntu on Xorg)**, pois o Wayland bloqueia o rastreamento global do mouse fora da janela da aplicação.

## Como Executar (Modo Rápido)

A aplicação inicia operando em memória automaticamente, sem precisar configurar o PostgreSQL:

```bash
git clone https://github.com/Victor350br/Acessibilidade-digital-para-deficientes-visuais.git
cd Acessibilidade-digital-para-deficientes-visuais
git checkout gabriel-branch
cd digital_acess_project
mvn clean compile exec:java
```
