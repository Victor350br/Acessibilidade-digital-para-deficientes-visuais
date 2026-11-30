package com.mycompany.digital_acess_project.view;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.Border;

/** Tela mantida diretamente em Java para preservar controles Swing acessíveis. */
public class mainTela extends JFrame {
    private final JCheckBox orientacao = new JCheckBox("Orientar posição do ponteiro");
    private final JCheckBox elementos = new JCheckBox("Identificar elementos por som");
    private final JSlider volume = new JSlider(0, 100, 50);
    private final JLabel volumeLabel = new JLabel();
    private final JButton ajuda = new JButton("Como usar (F1)");
    private final JButton atalho = new JButton("Configurar atalho");
    private final JLabel estado = new JLabel("Iniciando assistência");
    private static final Color FUNDO = new Color(18, 25, 36);
    private static final Color TEXTO = new Color(247, 249, 252);
    private static final Color FOCO = new Color(255, 214, 80);

    public mainTela() {
        super("Assistente de acessibilidade — F1: instruções");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        painel.setBackground(FUNDO);
        setContentPane(painel);
        JLabel titulo = new JLabel("Assistência sonora");
        titulo.setFont(new Font(Font.DIALOG, Font.BOLD, 25));
        adicionar(painel, titulo, 0, 12);
        adicionar(painel, new JLabel("Escolha os sons que deseja ouvir."), 1, 16);
        adicionar(painel, orientacao, 2, 6);
        adicionar(painel, new JLabel("Som contínuo ao mover o mouse e aviso nas bordas."), 3, 16);
        adicionar(painel, elementos, 4, 6);
        adicionar(painel, new JLabel("Sinais para botões, links, campos e imagens."), 5, 16);
        adicionar(painel, volumeLabel, 6, 4);
        adicionar(painel, volume, 7, 16);
        adicionar(painel, atalho, 8, 16);
        adicionar(painel, new JLabel("Estado da assistência"), 9, 6);
        adicionar(painel, estado, 10, 16);
        adicionar(painel, ajuda, 11, 12);
        for (Component c : painel.getComponents()) {
            c.setForeground(TEXTO); c.setBackground(FUNDO);
            if (c != titulo) c.setFont(new Font(Font.DIALOG, Font.PLAIN, 18));
        }
        ajuda.setBackground(new Color(38, 65, 100));
        atalho.setBackground(new Color(38, 65, 100));
        volumeLabel.setLabelFor(volume);
        volume.setMajorTickSpacing(25); volume.setPaintTicks(true);
        orientacao.setIcon(new Marca(false)); orientacao.setSelectedIcon(new Marca(true));
        elementos.setIcon(new Marca(false)); elementos.setSelectedIcon(new Marca(true));
        orientacao.setIconTextGap(10); elementos.setIconTextGap(10);
        orientacao.setMnemonic('O'); elementos.setMnemonic('E'); atalho.setMnemonic('A');
        acessivel(orientacao, "Orientar posição do ponteiro", "Som de localização e avisos de borda. Alt O.");
        acessivel(elementos, "Identificar elementos por som", "Sinais de botões, links, campos e imagens. Alt E.");
        acessivel(volume, "Volume dos sinais", "Use as setas para ajustar de 0 a 100 por cento.");
        acessivel(atalho, "Configurar atalho", "Escolha uma letra para usar com Ctrl e Alt. Alt A.");
        for (JComponent c : new JComponent[]{orientacao, elementos, volume, atalho, ajuda}) {
            Border normal = BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(3, 3, 3, 3), c.getBorder());
            Border destaque = BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(FOCO, 3), c.getBorder());
            c.setBorder(normal);
            c.addFocusListener(new java.awt.event.FocusAdapter() {
                public void focusGained(java.awt.event.FocusEvent e) { c.setBorder(destaque); }
                public void focusLost(java.awt.event.FocusEvent e) { c.setBorder(normal); }
            });
        }
        acessivel(ajuda, "Como usar. F1", "Abre as instruções do aplicativo.");
        getAccessibleContext().setAccessibleDescription("Pressione F1 para aprender a usar este aplicativo.");
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F1"), "instrucoes");
        getRootPane().getActionMap().put("instrucoes", new AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { ajuda.doClick(); }
        });
        atualizarVolume(); pack(); setMinimumSize(getSize()); setLocationRelativeTo(null);
    }

    private record Marca(boolean selecionada) implements Icon {
        public int getIconWidth() { return 24; }
        public int getIconHeight() { return 24; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D desenho = (Graphics2D) g.create();
            try {
                desenho.setColor(c.isEnabled() ? TEXTO : Color.GRAY);
                desenho.setStroke(new BasicStroke(2));
                desenho.drawRoundRect(x + 2, y + 2, 19, 19, 4, 4);
                if (selecionada) {
                    desenho.setStroke(new BasicStroke(3));
                    desenho.drawLine(x + 6, y + 12, x + 10, y + 16);
                    desenho.drawLine(x + 10, y + 16, x + 18, y + 7);
                }
            } finally { desenho.dispose(); }
        }
    }

    private void adicionar(JPanel painel, Component c, int linha, int espaco) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.gridy = linha; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0, 0, espaco, 0); painel.add(c, g);
    }
    private static void acessivel(JComponent c, String nome, String descricao) {
        c.getAccessibleContext().setAccessibleName(nome);
        c.getAccessibleContext().setAccessibleDescription(descricao);
    }
    public void atualizarVolume() { volumeLabel.setText("Volume dos sinais: " + volume.getValue() + "%"); }
    public void anunciarEstado(String titulo, String detalhes) {
        estado.getAccessibleContext().setAccessibleName(titulo + ". " + detalhes.replace("<br>", ". "));
        estado.setText("<html><b>" + titulo + "</b><br>" + detalhes + "</html>");
        Dimension d = getPreferredSize();
        if (getWidth() < d.width || getHeight() < d.height) setSize(Math.max(getWidth(), d.width), Math.max(getHeight(), d.height));
    }
    public JButton getBtnAjuda() { return ajuda; }
    public JCheckBox getCheckBox_localMouse() { return orientacao; }
    public JCheckBox getCheckBox_beepEmition() { return elementos; }
    public JSlider getVolume_slide() { return volume; }
    public JButton getBtnConfiguracoes() { return atalho; }
    public JLabel getLabelDescription() { return estado; }
}
