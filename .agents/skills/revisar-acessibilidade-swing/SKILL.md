---
name: revisar-acessibilidade-swing
description: Valida teclado, ampliação e leitores de tela após mudanças na janela Swing ou no feedback sonoro do assistente.
---

Abra a aplicação pela configuração Executar assistente de acessibilidade no VS Code ou por `.\mvnw.cmd compile exec:exec` no módulo Maven. A tela é mantida em Java Swing com layout mantido diretamente em Java.

- Percorra os controles com Tab e Shift+Tab. Ajuste o volume com as setas, altere o atalho sem mouse e confirme que o foco retorna ao botão.
- A 200% no Windows, confira o foco visível, texto legível, estado, porcentagem e diálogos sem cortes.
- Com o Java Access Bridge habilitado no JDK usado, confira se o leitor anuncia rótulo, valor do volume, estado e mensagens. Teste NVDA e JAWS separadamente quando disponíveis.
- Em outro aplicativo, mova o ponteiro entre área vazia, botão, outro botão, link e campo. Confira silêncio com o cursor imóvel, retorno ao movimento e legibilidade da fala enquanto os sinais tocam.
- Registre sistema, leitor, cenário, resultado observado e testes que ainda dependem de uma pessoa. A inspeção da API Swing não comprova anúncio ou compreensão auditiva.
