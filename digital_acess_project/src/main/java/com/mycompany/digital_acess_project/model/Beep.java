package com.mycompany.digital_acess_project.model;

import java.awt.Rectangle;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** Reproduz os sinais do assistente em uma saída estéreo compartilhada. */
public class Beep {
    private static final int TAXA_AMOSTRAGEM = SomOrientacao.TAXA_AMOSTRAGEM;
    private static final AudioFormat FORMATO = new AudioFormat(TAXA_AMOSTRAGEM, 16, 2, true, false);
    private static final int BLOCO_ORIENTACAO = TAXA_AMOSTRAGEM / 100;
    private static final int BYTES_POR_BLOCO = BLOCO_ORIENTACAO * FORMATO.getFrameSize();
    private static final int FILA_ORIENTACAO = 4 * BYTES_POR_BLOCO;

    private final SomOrientacao orientacao = new SomOrientacao();
    private double frequencia = 800;
    private double panEstereo;
    private double proporcaoVertical = 0.5;
    private double volume;
    private SourceDataLine linha;
    private long tentarApos;
    private boolean falhaAudioInformada;

    public Beep(double volume) {
        setVolume(volume);
    }

    public synchronized void atualizarFrequencia(PosicaoMouse posicao, int larguraTela, int alturaTela) {
        if (alturaTela > 0) {
            proporcaoVertical = Math.clamp((double) posicao.getY() / alturaTela, 0, 1);
            frequencia = 1200 - proporcaoVertical * 800;
        }
        if (larguraTela > 0) {
            double proporcaoX = Math.clamp((double) posicao.getX() / larguraTela, 0, 1);
            panEstereo = proporcaoX * 2 - 1;
        }
    }

    public synchronized void atualizarFrequencia(PosicaoMouse posicao, Rectangle area) {
        atualizarFrequencia(new PosicaoMouse(posicao.getX() - area.x, posicao.getY() - area.y),
                Math.max(1, area.width - 1), Math.max(1, area.height - 1));
    }

    public synchronized void atualizarFrequencia(PosicaoMouse posicao, int alturaTela) {
        atualizarFrequencia(posicao, 0, alturaTela);
    }

    public synchronized boolean emitir() {
        if (volume <= 0 || !preparar()) return false;
        int capacidade = linha.getBufferSize();
        int disponivel = linha.available();
        int naFila = capacidade - disponivel;
        // Completa uma fila curta de áudio para cobrir a variação do intervalo de agendamento.
        while (naFila < FILA_ORIENTACAO && disponivel >= BYTES_POR_BLOCO) {
            var estereo = orientacao.renderizar(frequencia, panEstereo, proporcaoVertical, BLOCO_ORIENTACAO);
            if (!reproduzir(estereo[0], estereo[1], 0.19)) return false;
            naFila += BYTES_POR_BLOCO;
            disponivel -= BYTES_POR_BLOCO;
        }
        return true;
    }

    public synchronized void encerrarOrientacao() {
        var estereo = orientacao.encerrar();
        if (estereo != null && linha != null) reproduzir(estereo[0], estereo[1], 0.19);
    }

    public synchronized void emitirConfirmacao(double frequencia, int duracaoMs) {
        emitirTom(frequencia, duracaoMs, 0.35);
    }

    public synchronized void emitirElemento(ElementoDetectado.Tipo tipo) {
        var estereo = SomElemento.gerar(tipo, frequencia, panEstereo, proporcaoVertical);
        reproduzir(estereo[0], estereo[1], 0.32);
    }

    public synchronized int intervaloElementoMs() {
        return SomElemento.intervaloMs(panEstereo);
    }

    public synchronized void interromperPulso() {
        orientacao.reiniciar();
        if (linha != null) linha.flush();
    }

    public synchronized void parar() {
        orientacao.reiniciar();
        if (linha != null) {
            linha.stop();
            linha.flush();
            linha.close();
            linha = null;
        }
    }

    private void emitirTom(double hz, int ms, double nivel) {
        if (volume <= 0 || indisponivel()) return;
        double[] pulso = new double[TAXA_AMOSTRAGEM * ms / 1000];
        for (int i = 0; i < pulso.length; i++) {
            pulso[i] = Math.sin(2 * Math.PI * hz * i / TAXA_AMOSTRAGEM) * envelope(i, pulso.length);
        }
        reproduzir(pulso, pulso, nivel);
    }

    private static double envelope(int amostra, int tamanho) {
        return Math.clamp(Math.min(amostra / 264.0, (tamanho - 1 - amostra) / 440.0), 0, 1);
    }

    private boolean reproduzir(double[] esquerda, double[] direita, double nivel) {
        if (volume <= 0 || !preparar()) return false;
        try {
            byte[] dados = new byte[esquerda.length * FORMATO.getFrameSize()];
            if (linha.available() < dados.length) return false;
            double ganho = nivel * volume / 100.0;
            for (int i = 0; i < esquerda.length; i++) {
                escreverAmostra(dados, i * 4, esquerda[i] * ganho);
                escreverAmostra(dados, i * 4 + 2, direita[i] * ganho);
            }
            return linha.write(dados, 0, dados.length) == dados.length;
        } catch (IllegalArgumentException | IllegalStateException e) {
            aguardarDispositivo(e);
            return false;
        }
    }

    public synchronized boolean preparar() {
        if (indisponivel()) return false;
        if (linha != null && linha.isOpen()) return true;
        if (linha != null) parar();
        try {
            linha = AudioSystem.getSourceDataLine(FORMATO);
            linha.open(FORMATO, 8192 * FORMATO.getFrameSize());
            linha.start();
            orientacao.renderizar(frequencia, panEstereo, proporcaoVertical, BLOCO_ORIENTACAO);
            orientacao.reiniciar();
            byte[] silencio = new byte[FORMATO.getFrameSize()];
            linha.write(silencio, 0, silencio.length);
            if (falhaAudioInformada) System.err.println("Saída de áudio recuperada.");
            falhaAudioInformada = false;
            return true;
        } catch (LineUnavailableException | IllegalArgumentException e) {
            aguardarDispositivo(e);
            return false;
        }
    }

    private void aguardarDispositivo(Exception e) {
        parar();
        tentarApos = System.nanoTime() + TimeUnit.SECONDS.toNanos(1);
        if (!falhaAudioInformada) System.err.println("Saída de áudio indisponível: " + e.getMessage());
        falhaAudioInformada = true;
    }

    private boolean indisponivel() {
        return tentarApos != 0 && System.nanoTime() - tentarApos < 0;
    }

    private static void escreverAmostra(byte[] pcm, int indice, double valor) {
        int amostra = (int) (Math.clamp(valor, -1, 1) * Short.MAX_VALUE);
        pcm[indice] = (byte) amostra;
        pcm[indice + 1] = (byte) (amostra >> 8);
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
        if (volume == 0 && this.volume > 0) interromperPulso();
        this.volume = volume;
    }
}
