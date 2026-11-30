package com.mycompany.digital_acess_project.model;

import java.awt.Dimension;
import java.awt.Toolkit;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

public class TesteModel {

    public static void main(String[] args) {

        PosicaoMouse mouse = new PosicaoMouse();

        Beep beep = new Beep(70);

        Dimension tamanhoTela =
                Toolkit.getDefaultToolkit()
                        .getScreenSize();

        int alturaTela =
                tamanhoTela.height;

        boolean[] executando = {true};

        JFrame janela = new JFrame(
                "Localizador Sonoro do Mouse"
        );

        janela.setSize(350, 180);
        janela.setLocationRelativeTo(null);
        janela.setDefaultCloseOperation(
                JFrame.DO_NOTHING_ON_CLOSE
        );

        JLabel texto = new JLabel(
                "<html><center>"
                + "Localizador sonoro ativo.<br><br>"
                + "Mova o mouse pela tela.<br>"
                + "A frequência do beep varia conforme "
                + "a posição vertical."
                + "</center></html>",
                SwingConstants.CENTER
        );

        JButton botaoParar = new JButton("PARAR");

        botaoParar.addActionListener(e -> {

            executando[0] = false;

            janela.dispose();

            System.out.println();
            System.out.println(
                    "Programa encerrado."
            );
        });

        janela.setLayout(
                new java.awt.BorderLayout(10, 10)
        );

        janela.add(
                texto,
                java.awt.BorderLayout.CENTER
        );

        janela.add(
                botaoParar,
                java.awt.BorderLayout.SOUTH
        );

        janela.setVisible(true);

        while (executando[0]) {

            // Atualiza a posição real do mouse
            mouse.atualizar();

            // Calcula a frequência
            beep.atualizarFrequencia(
                    mouse,
                    alturaTela
            );

            System.out.println(
                    "X: "
                    + mouse.getX()
                    + " | Y: "
                    + mouse.getY()
                    + " | Frequência: "
                    + (int) beep.getFrequencia()
                    + " Hz"
            );

            // Emite o beep
            beep.emitir();

            try {

                Thread.sleep(50);

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}
