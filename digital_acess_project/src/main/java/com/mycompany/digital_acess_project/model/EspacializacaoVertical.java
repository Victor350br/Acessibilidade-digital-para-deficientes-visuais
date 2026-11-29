package com.mycompany.digital_acess_project.model;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Filtragem binaural com respostas de impulso KEMAR a 44,1 kHz. */
public final class EspacializacaoVertical {
    private static final int AMOSTRAS = 128;
    private static final double[][][][] RESPOSTAS = carregar();

    private EspacializacaoVertical() {}

    private static double[][] selecionar(double pan, double proporcaoY) {
        double x = 2 * Math.min(1, Math.abs(pan));
        double y = 2 * (1 - Math.max(0, Math.min(1, proporcaoY)));
        int x0 = Math.min(1, (int) x);
        int y0 = Math.min(1, (int) y);
        double[] pesos = {(1 - (x - x0)) * (1 - (y - y0)), (x - x0) * (1 - (y - y0)),
                (1 - (x - x0)) * (y - y0), (x - x0) * (y - y0)};
        double[][] coeficientes = new double[2][AMOSTRAS];
        for (int canal = 0; canal < 2; canal++) {
            int ouvido = pan < 0 ? 1 - canal : canal;
            for (int k = 0; k < AMOSTRAS; k++) {
                coeficientes[canal][k] = pesos[0] * RESPOSTAS[y0][x0][ouvido][k]
                        + pesos[1] * RESPOSTAS[y0][x0 + 1][ouvido][k]
                        + pesos[2] * RESPOSTAS[y0 + 1][x0][ouvido][k]
                        + pesos[3] * RESPOSTAS[y0 + 1][x0 + 1][ouvido][k];
            }
        }
        return coeficientes;
    }

    /** Mantém o histórico do sinal entre os blocos enviados ao dispositivo. */
    static final class FiltroContinuo {
        private static final int TRANSICAO = 221;
        // A segunda cópia permite ler os 128 valores anteriores sem voltar ao início.
        private final double[] historico = new double[2 * AMOSTRAS];
        private double[][] anterior;
        private double[][] destino;
        private double pan;
        private double y;
        private int indice;
        private int transicao;

        double[][] filtrar(double[] mono, double pan, double y) {
            if (destino == null) {
                destino = selecionar(pan, y);
                transicao = TRANSICAO;
                this.pan = pan;
                this.y = y;
            } else if (pan != this.pan || y != this.y) {
                double peso = (double) transicao / TRANSICAO;
                if (transicao == TRANSICAO) {
                    anterior = destino;
                } else {
                    for (int canal = 0; canal < 2; canal++) {
                        for (int k = 0; k < AMOSTRAS; k++) {
                            anterior[canal][k] += (destino[canal][k] - anterior[canal][k]) * peso;
                        }
                    }
                }
                destino = selecionar(pan, y);
                transicao = 0;
                this.pan = pan;
                this.y = y;
            }

            double[][] estereo = new double[2][mono.length];
            for (int i = 0; i < mono.length; i++) {
                historico[indice] = historico[indice + AMOSTRAS] = mono[i];
                int atual = indice + AMOSTRAS;
                if (transicao < TRANSICAO) {
                    double peso = (double) ++transicao / TRANSICAO;
                    for (int canal = 0; canal < 2; canal++) {
                        double[] inicio = anterior[canal];
                        double[] fim = destino[canal];
                        double soma = 0;
                        for (int k = 0; k < AMOSTRAS; k++) {
                            soma += historico[atual - k] * (inicio[k] + (fim[k] - inicio[k]) * peso);
                        }
                        estereo[canal][i] = soma;
                    }
                } else {
                    for (int canal = 0; canal < 2; canal++) {
                        double[] ganho = destino[canal];
                        double soma = 0;
                        for (int k = 0; k < AMOSTRAS; k++) soma += historico[atual - k] * ganho[k];
                        estereo[canal][i] = soma;
                    }
                }
                indice = (indice + 1) % AMOSTRAS;
            }
            return estereo;
        }
    }

    private static double[][][][] carregar() {
        var recurso = EspacializacaoVertical.class.getResourceAsStream("/audio/kemar.bin");
        if (recurso == null) throw new IllegalStateException("Respostas KEMAR ausentes.");
        var dados = new double[3][3][2][AMOSTRAS];
        try (var entrada = new DataInputStream(recurso)) {
            for (double[][][] elevacao : dados) {
                for (double[][] azimute : elevacao) {
                    for (int i = 0; i < AMOSTRAS; i++) {
                        for (double[] ouvido : azimute) ouvido[i] = entrada.readShort() / 32768.0;
                    }
                }
                for (int i = 0; i < AMOSTRAS; i++) {
                    double meio = (elevacao[0][0][i] + elevacao[0][1][i]) / 2;
                    elevacao[0][0][i] = meio;
                    elevacao[0][1][i] = meio;
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Respostas KEMAR inválidas.", e);
        }
        return dados;
    }
}
