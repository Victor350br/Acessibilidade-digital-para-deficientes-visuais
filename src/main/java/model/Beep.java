package main.java.model;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

public class Beep {

    private double frequencia;
    private double volume;

    public Beep(double volume) {

        this.frequencia = 800;
        this.volume = volume;
    }

    /**
     * Calcula a frequência com base na posição
     * vertical do mouse.
     *
     * Parte superior da tela = frequência alta
     * Parte inferior da tela = frequência baixa
     */
    public void atualizarFrequencia(
            PosicaoMouse posicao,
            int alturaTela) {

        double proporcao =
                (double) posicao.getY() / alturaTela;

        frequencia =
                1200 - (proporcao * 800);

        if (frequencia < 400) {
            frequencia = 400;
        }

        if (frequencia > 1200) {
            frequencia = 1200;
        }
    }

    /**
     * Emite um beep utilizando a frequência atual.
     */
    public void emitir() {

        final float taxaAmostragem = 44100;
        final int duracao = 100;

        AudioFormat formato = new AudioFormat(
                taxaAmostragem,
                8,
                1,
                true,
                false
        );

        try {

            SourceDataLine linha =
                    AudioSystem.getSourceDataLine(formato);

            linha.open(formato);
            linha.start();

            byte[] dados =
                    new byte[(int) (taxaAmostragem * duracao / 1000)];

            for (int i = 0; i < dados.length; i++) {

                double tempo =
                        i / taxaAmostragem;

                dados[i] =
                        (byte) (
                                Math.sin(
                                        2 * Math.PI
                                        * frequencia
                                        * tempo
                                ) * 127
                        );
            }

            linha.write(
                    dados,
                    0,
                    dados.length
            );

            linha.drain();
            linha.stop();
            linha.close();

        } catch (Exception e) {

            System.err.println(
                    "Erro ao emitir beep: "
                    + e.getMessage()
            );
        }
    }

    public double getFrequencia() {
        return frequencia;
    }

    public double getVolume() {
        return volume;
    }

    public void setVolume(double volume) {
        this.volume = volume;
    }
}