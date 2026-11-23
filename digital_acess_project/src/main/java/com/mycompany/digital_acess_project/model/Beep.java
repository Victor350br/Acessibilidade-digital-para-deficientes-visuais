package com.mycompany.digital_acess_project.model;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** Gera o sinal sonoro usado para indicar a posição vertical do mouse. */
public class Beep {

    private static final float TAXA_AMOSTRAGEM = 44100f;
    private static final int AMOSTRAS_POR_CICLO = 2205; // 50 ms
    private static final AudioFormat FORMATO = new AudioFormat(
            TAXA_AMOSTRAGEM, 16, 1, true, false);

    private double frequencia = 800;
    private double volume;
    private SourceDataLine linha;

    public Beep(double volume) {
        setVolume(volume);
    }

    public synchronized void atualizarFrequencia(PosicaoMouse posicao, int alturaTela) {
        if (alturaTela <= 0) {
            return;
        }
        double proporcao = Math.max(0, Math.min(1, (double) posicao.getY() / alturaTela));
        frequencia = 1200 - proporcao * 800;
    }

    /** Escreve um bloco curto na linha aberta, evitando reabrir o dispositivo a cada ciclo. */
    public synchronized boolean emitir() {
        if (volume <= 0) {
            return false;
        }
        try {
            if (linha == null || !linha.isOpen()) {
                linha = AudioSystem.getSourceDataLine(FORMATO);
                linha.open(FORMATO, AMOSTRAS_POR_CICLO * 2 * 2);
                linha.start();
            }

            byte[] dados = new byte[AMOSTRAS_POR_CICLO * 2];
            double amplitude = Short.MAX_VALUE * 0.5 * (volume / 100.0);
            for (int i = 0; i < AMOSTRAS_POR_CICLO; i++) {
                short amostra = (short) (Math.sin(2 * Math.PI * frequencia * i / TAXA_AMOSTRAGEM)
                        * amplitude);
                dados[i * 2] = (byte) (amostra & 0xff);
                dados[i * 2 + 1] = (byte) ((amostra >>> 8) & 0xff);
            }
            linha.write(dados, 0, dados.length);
            return true;
        } catch (LineUnavailableException | IllegalArgumentException e) {
            System.err.println("Nao foi possivel iniciar o audio do beep: " + e);
            parar();
            return false;
        }
    }

    /** Encerra e libera o dispositivo de áudio quando o recurso é desativado. */
    public synchronized void parar() {
        if (linha != null) {
            if (linha.isOpen()) {
                linha.stop();
                linha.flush();
            }
            linha.close();
            linha = null;
        }
    }

    public synchronized double getFrequencia() {
        return frequencia;
    }

    public synchronized double getVolume() {
        return volume;
    }

    public synchronized void setVolume(double volume) {
        if (Double.isNaN(volume) || volume < 0 || volume > 100) {
            throw new IllegalArgumentException("O volume deve estar entre 0 e 100.");
        }
        this.volume = volume;
    }
}
