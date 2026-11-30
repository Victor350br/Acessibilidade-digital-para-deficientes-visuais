package com.mycompany.digital_acess_project.model;

/** Posiciona os avisos de elementos e define sua cadência horizontal. */
final class SomElemento {
    private SomElemento() {}

    static int intervaloMs(double pan) {
        return (int) Math.round(500 - 220 * Math.clamp(pan, -1, 1));
    }

    static double[][] gerar(ElementoDetectado.Tipo tipo, double frequencia, double pan, double y) {
        int duracaoMs = switch (tipo) {
            case BOTAO, LINK -> 60;
            case CAMPO_TEXTO -> 115;
            case IMAGEM -> 140;
        };
        double[] sinal = new double[SomOrientacao.TAXA_AMOSTRAGEM * duracaoMs / 1000];
        for (int i = 0; i < sinal.length; i++) {
            double tempoMs = i * 1000.0 / SomOrientacao.TAXA_AMOSTRAGEM;
            double envoltoria;
            if (tipo == ElementoDetectado.Tipo.CAMPO_TEXTO) {
                double toque = tempoMs < 35 ? tempoMs : tempoMs - 80;
                envoltoria = toque >= 0 && toque < 32
                        ? Math.min(Math.min(toque / 5, (32 - toque) / 8), 1) : 0;
            } else {
                envoltoria = Math.max(0, Math.min(Math.min(tempoMs / 6, (duracaoMs - 3 - tempoMs) / 12), 1));
            }
            double fase = 2 * Math.PI * frequencia * i / SomOrientacao.TAXA_AMOSTRAGEM;
            double valor = Math.sin(fase);
            if (tipo == ElementoDetectado.Tipo.IMAGEM) {
                valor = (valor + 0.42 * Math.sin(fase * 1.25) + 0.26 * Math.sin(fase * 1.5)) / 1.68;
            } else if (tipo == ElementoDetectado.Tipo.BOTAO || tipo == ElementoDetectado.Tipo.LINK) {
                valor = 0.78 * valor + 0.22 * Math.sin(fase * 2);
            }
            sinal[i] = valor * envoltoria * 0.7;
        }
        return new EspacializacaoVertical.FiltroContinuo().filtrar(sinal, pan, y);
    }

}
