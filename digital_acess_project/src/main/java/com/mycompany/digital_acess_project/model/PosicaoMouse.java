package com.mycompany.digital_acess_project.model;

import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.PointerInfo;
import java.awt.Rectangle;

public class PosicaoMouse {

    private int x;
    private int y;
    private Rectangle area;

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

        PointerInfo ponteiro = MouseInfo.getPointerInfo();
        if (ponteiro == null) {
            area = null;
            return;
        }
        Point posicao = ponteiro.getLocation();
        area = ponteiro.getDevice().getDefaultConfiguration().getBounds();
        x = posicao.x;
        y = posicao.y;
    }

    public Rectangle getArea() {
        return area;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}
