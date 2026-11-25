package com.mycompany.digital_acess_project.model;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** Gera o sinal sonoro estéreo usado para indicar a posição (X, Y) do mouse. */
public class Beep {

    private static final float TAXA_AMOSTRAGEM = 44100f;
    private static final int AMOSTRAS_POR_CICLO = 2205; // 50 ms
    // 2 canais (Estéreo: Esquerdo e Direito)
    private static final AudioFormat FORMATO = new AudioFormat(
            TAXA_AMOSTRAGEM, 16, 2, true, false);

    private double frequencia = 800;
    private double panEstereo = 0.0; // -1.0 (Esquerda) a +1.0 (Direita)
    private double volume;
    private SourceDataLine linha;

    public Beep(double volume) {
        setVolume(volume);
    }

    public synchronized void atualizarFrequencia(PosicaoMouse posicao, int larguraTela, int alturaTela) {
        if (alturaTela > 0) {
            double proporcaoY = Math.max(0, Math.min(1, (double) posicao.getY() / alturaTela));
            frequencia = 1200 - proporcaoY * 800; // 1200 Hz (topo) até 400 Hz (base)
        }
        if (larguraTela > 0) {
            double proporcaoX = Math.max(0, Math.min(1, (double) posicao.getX() / larguraTela));
            panEstereo = (proporcaoX * 2.0) - 1.0; // Mapeia [0..1] para [-1.0..+1.0]
        }
    }

    // Mantido por compatibilidade caso algum teste antigo chame com 2 parâmetros
    public synchronized void atualizarFrequencia(PosicaoMouse posicao, int alturaTela) {
        atualizarFrequencia(posicao, 0, alturaTela);
    }

    /** Escreve um bloco curto estéreo na linha aberta. */
    public synchronized boolean emitir() {
        if (volume <= 0) {
            return false;
        }
        try {
            if (linha == null || !linha.isOpen()) {
                linha = AudioSystem.getSourceDataLine(FORMATO);
                // 4 bytes por frame (2 bytes canal esquerdo + 2 bytes canal direito)
                linha.open(FORMATO, AMOSTRAS_POR_CICLO * 4 * 2);
                linha.start();
            }

            byte[] dados = new byte[AMOSTRAS_POR_CICLO * 4];
            double amplitudeBase = Short.MAX_VALUE * 0.5 * (volume / 100.0);

            // Cálculo de ganho estéreo (Constant Power / Linear balance)
            double ganhoEsquerdo = Math.min(1.0, 1.0 - panEstereo);
            double ganhoDireito = Math.min(1.0, 1.0 + panEstereo);

            for (int i = 0; i < AMOSTRAS_POR_CICLO; i++) {
                double onda = Math.sin(2 * Math.PI * frequencia * i / TAXA_AMOSTRAGEM) * amplitudeBase;

                short amostraEsq = (short) (onda * ganhoEsquerdo);
                short amostraDir = (short) (onda * ganhoDireito);

                int idx = i * 4;
                // Canal Esquerdo (Little Endian)
                dados[idx] = (byte) (amostraEsq & 0xff);
                dados[idx + 1] = (byte) ((amostraEsq >>> 8) & 0xff);
                // Canal Direito (Little Endian)
                dados[idx + 2] = (byte) (amostraDir & 0xff);
                dados[idx + 3] = (byte) ((amostraDir >>> 8) & 0xff);
            }
            linha.write(dados, 0, dados.length);
            return true;
        } catch (LineUnavailableException | IllegalArgumentException e) {
            System.err.println("Nao foi possivel iniciar o audio do beep: " + e);
            parar();
            return false;
        }
    }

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
    /** Emite um pulso curto de confirmacao (ex: 1000Hz ao ativar, 450Hz ao desativar). */
    public synchronized void emitirConfirmacao(double freqConfirmacao, int duracaoMs) {
        double vol = volume > 0 ? volume : 50;
        int numAmostras = (int) ((TAXA_AMOSTRAGEM * duracaoMs) / 1000.0);
        try (SourceDataLine linhaConf = AudioSystem.getSourceDataLine(FORMATO)) {
            linhaConf.open(FORMATO);
            linhaConf.start();
            byte[] dados = new byte[numAmostras * 4];
            double amplitude = Short.MAX_VALUE * 0.5 * (vol / 100.0);
            for (int i = 0; i < numAmostras; i++) {
                short amostra = (short) (Math.sin(2 * Math.PI * freqConfirmacao * i / TAXA_AMOSTRAGEM) * amplitude);
                int idx = i * 4;
                dados[idx] = (byte) (amostra & 0xff);
                dados[idx + 1] = (byte) ((amostra >>> 8) & 0xff);
                dados[idx + 2] = (byte) (amostra & 0xff);
                dados[idx + 3] = (byte) ((amostra >>> 8) & 0xff);
            }
            linhaConf.write(dados, 0, dados.length);
            linhaConf.drain();
        } catch (LineUnavailableException e) {
            System.err.println("Erro ao emitir confirmacao sonora: " + e.getMessage());
        }
    }

    public synchronized double getFrequencia() {
        return frequencia;
    }

    public synchronized double getPanEstereo() {
        return panEstereo;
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