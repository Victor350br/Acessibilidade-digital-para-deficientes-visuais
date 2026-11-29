package com.mycompany.digital_acess_project.model;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

/** Usa o deslocamento bruto do dispositivo, mesmo quando o cursor foi limitado pelo Windows. */
public final class TentativaExtremidade {
    private TentativaExtremidade() {}

    public static boolean ocorreu(Point cursor, int deltaX, int deltaY, List<Rectangle> telas) {
        if (telas.stream().noneMatch(tela -> tela.contains(cursor))) return false;
        if (deltaX != 0 && deltaY != 0 && !foraDasTelas(new Point(
                cursor.x + Integer.signum(deltaX), cursor.y + Integer.signum(deltaY)), telas)) return false;
        return foraDasTelas(new Point(cursor.x + Integer.signum(deltaX), cursor.y), telas)
                || foraDasTelas(new Point(cursor.x, cursor.y + Integer.signum(deltaY)), telas);
    }

    private static boolean foraDasTelas(Point ponto, List<Rectangle> telas) {
        return telas.stream().noneMatch(tela -> tela.contains(ponto));
    }
}
