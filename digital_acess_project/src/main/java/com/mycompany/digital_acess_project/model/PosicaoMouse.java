package com.mycompany.digital_acess_project.model;

import java.awt.MouseInfo;
import java.awt.Point;

public class PosicaoMouse {

    private int x;
    private int y;

    public PosicaoMouse() {
        atualizar();
    }

    public PosicaoMouse(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Atualiza a posição do mouse para a posição
     * atual do cursor na tela.
     */
    public void atualizar() {

        Point posicao = MouseInfo.getPointerInfo().getLocation();

        this.x = (int) posicao.getX();
        this.y = (int) posicao.getY();
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}
