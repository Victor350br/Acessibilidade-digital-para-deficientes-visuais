package com.mycompany.digital_acess_project.view;

import java.awt.*;
import javax.swing.*;

/** Ajuda textual acessível ao leitor de tela. */
public final class Instrucoes {
    private Instrucoes() {}
    public static String texto(String letra) {
        return "Este aplicativo ajuda você a localizar o ponteiro e reconhecer elementos por sons.\n\n"
                + "Orientar posição do ponteiro: som contínuo enquanto o mouse se move. "
                + "O som acompanha esquerda e direita. Em cima é mais agudo e embaixo mais grave. "
                + "Ao parar, a orientação silencia. Três pulsos avisam uma tentativa de ultrapassar a borda.\n\n"
                + "Identificar elementos por som: um toque para botões e links, dois toques para campos de texto "
                + "e um acorde para imagens. As duas opções funcionam separadamente.\n\n"
                + "Use Tab e Shift Tab para navegar, Espaço para marcar opções e as setas para ajustar o volume. "
                + "Alt O seleciona orientação e Alt E seleciona identificação.\n\n"
                + "Ctrl Alt " + letra + " pausa ou retoma a assistência. Configurar atalho permite trocar a letra.\n\n"
                + "O NVDA, JAWS ou Orca lê os textos e controles. Os sons dão prioridade à fala reconhecida do leitor. "
                + "A identificação depende das informações fornecidas pelo aplicativo sob o mouse.\n\n"
                + "Durante esta ajuda, os sons de navegação ficam pausados. Pressione Escape para voltar às suas escolhas. "
                + "F1 na janela principal abre estas instruções novamente.";
    }
    public static void mostrar(JFrame dono, String letra,
            java.util.function.Consumer<com.mycompany.digital_acess_project.model.ElementoDetectado.Tipo> exemplo) {
        JDialog janela = new JDialog(dono, "Como usar — Esc: voltar", true);
        JTextArea texto = new JTextArea(texto(letra), 16, 44);
        texto.setEditable(false); texto.setLineWrap(true); texto.setWrapStyleWord(true);
        texto.setFont(new Font(Font.DIALOG, Font.PLAIN, 18));
        texto.setBackground(new Color(18, 25, 36)); texto.setForeground(Color.WHITE);
        texto.setMargin(new Insets(16, 16, 16, 16));
        texto.getAccessibleContext().setAccessibleName("Instruções do assistente");
        texto.getAccessibleContext().setAccessibleDescription("Use as setas para ler o texto completo. Tab acessa os exemplos sonoros e o botão Voltar.");
        texto.setCaretPosition(0);
        janela.add(new JScrollPane(texto), BorderLayout.CENTER);
        JButton fechar = new JButton("Voltar (Esc)"); fechar.setFont(texto.getFont());
        fechar.addActionListener(e -> janela.dispose());
        JPanel acoes = new JPanel(new GridLayout(0, 1, 4, 4));
        var tipos = new com.mycompany.digital_acess_project.model.ElementoDetectado.Tipo[]{
            com.mycompany.digital_acess_project.model.ElementoDetectado.Tipo.BOTAO,
            com.mycompany.digital_acess_project.model.ElementoDetectado.Tipo.CAMPO_TEXTO,
            com.mycompany.digital_acess_project.model.ElementoDetectado.Tipo.IMAGEM};
        String[] nomes = {"Ouvir exemplo: botão ou link", "Ouvir exemplo: campo de texto", "Ouvir exemplo: imagem"};
        for (int i = 0; i < tipos.length; i++) {
            var tipo = tipos[i];
            JButton botao = new JButton(nomes[i]);
            botao.setFont(texto.getFont());
            botao.addActionListener(e -> exemplo.accept(tipo));
            acoes.add(botao);
        }
        acoes.add(fechar);
        janela.add(acoes, BorderLayout.SOUTH);
        janela.getRootPane().registerKeyboardAction(e -> janela.dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        janela.pack();
        Rectangle tela = dono.getGraphicsConfiguration().getBounds();
        janela.setSize(Math.min(janela.getWidth(), tela.width - 80), Math.min(janela.getHeight(), tela.height - 100));
        janela.setLocationRelativeTo(dono);
        janela.addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowOpened(java.awt.event.WindowEvent e) { texto.requestFocusInWindow(); }
        });
        janela.setVisible(true);
    }
}
