package com.mycompany.digital_acess_project.model;

import java.util.concurrent.TimeUnit;

public final class Orientacao {
    private static final long LIMITE_IMOBILIDADE = TimeUnit.MILLISECONDS.toNanos(200);
    private boolean temPosicao;
    private boolean moveu;
    private int x;
    private int y;
    private long ultimoMovimento;

    public boolean deveTocar(int novoX, int novoY, long agora) {
        if (temPosicao && (x != novoX || y != novoY)) {
            ultimoMovimento = agora;
            moveu = true;
        }
        x = novoX;
        y = novoY;
        temPosicao = true;
        return moveu && agora - ultimoMovimento < LIMITE_IMOBILIDADE;
    }

    public void reiniciar() {
        temPosicao = false;
        moveu = false;
    }
}
