package com.mycompany.digital_acess_project.controller;

import static java.util.concurrent.TimeUnit.MILLISECONDS;

final class SequenciaLimite {
    static final int DURACAO_PULSO_MS = 70;
    private static final long INTERVALO_PULSOS = MILLISECONDS.toNanos(140);
    private static final long DURACAO_PULSO = MILLISECONDS.toNanos(DURACAO_PULSO_MS);

    private int restantes;
    private long proximoPulso;
    private long fimUltimoPulso;
    private boolean ultimoPulsoEmitido;

    void iniciar(long agora) {
        restantes = 3;
        proximoPulso = agora;
        ultimoPulsoEmitido = false;
    }

    boolean ocupada(long agora) {
        return restantes > 0 || (ultimoPulsoEmitido && agora - fimUltimoPulso < 0);
    }

    boolean emitirSeDevido(long agora) {
        if (restantes == 0 || agora - proximoPulso < 0) return false;
        restantes--;
        if (restantes > 0) {
            proximoPulso = agora + INTERVALO_PULSOS;
        } else {
            ultimoPulsoEmitido = true;
            fimUltimoPulso = agora + DURACAO_PULSO;
        }
        return true;
    }

    void cancelar() {
        restantes = 0;
        ultimoPulsoEmitido = false;
    }
}
