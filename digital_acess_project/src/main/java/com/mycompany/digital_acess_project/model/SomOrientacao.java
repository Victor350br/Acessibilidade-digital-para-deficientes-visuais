package com.mycompany.digital_acess_project.model;



/** Sintetiza a orientação mantendo fase e filtro entre os blocos de áudio. */
final class SomOrientacao {
    static final int TAXA_AMOSTRAGEM = 44100;
    private static final int SUAVIZACAO_AMOSTRAS = 1323;
    private static final double SUAVIZACAO_FREQUENCIA = 1 - Math.exp(-1.0 / 352.8);
    private static final double VOLTA = 2 * Math.PI;

    private EspacializacaoVertical.FiltroContinuo filtro;
    private double fase;
    private double frequenciaAtual;
    private double frequenciaDestino;
    private double pan;
    private double y;
    private int ataque;

    double[][] renderizar(double frequencia, double pan, double y, int quantidade) {
        if (filtro == null) {
            filtro = new EspacializacaoVertical.FiltroContinuo();
            frequenciaAtual = frequencia;
        }
        frequenciaDestino = frequencia;
        this.pan = pan;
        this.y = y;
        return gerar(quantidade, false);
    }

    double[][] encerrar() {
        if (filtro == null) return null;
        var saida = gerar(SUAVIZACAO_AMOSTRAS, true);
        reiniciar();
        return saida;
    }

    void reiniciar() {
        filtro = null;
        fase = 0;
        ataque = 0;
    }

    private double[][] gerar(int quantidade, boolean encerrar) {
        double[] mono = new double[quantidade];
        for (int i = 0; i < quantidade; i++) {
            frequenciaAtual += (frequenciaDestino - frequenciaAtual) * SUAVIZACAO_FREQUENCIA;
            mono[i] = 0.42 * Math.sin(fase);
            fase += VOLTA * frequenciaAtual / TAXA_AMOSTRAGEM;
            if (fase >= VOLTA) fase -= VOLTA;
        }
        var estereo = filtro.filtrar(mono, pan, y);
        for (int i = 0; i < quantidade; i++) {
            double ganho = (double) ataque / SUAVIZACAO_AMOSTRAS;
            if (ataque < SUAVIZACAO_AMOSTRAS) ataque++;
            if (encerrar) ganho *= (double) (quantidade - 1 - i) / (quantidade - 1);
            estereo[0][i] *= ganho;
            estereo[1][i] *= ganho;
        }
        return estereo;
    }
}
