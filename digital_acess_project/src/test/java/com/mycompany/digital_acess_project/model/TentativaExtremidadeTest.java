package com.mycompany.digital_acess_project.model;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class TentativaExtremidadeTest {
    private final List<Rectangle> telas = List.of(new Rectangle(-100, 0, 100, 100),
            new Rectangle(0, 0, 100, 100));

    @Test public void reconheceTentativaSomenteParaForaDaAreaFisica() {
        assertTrue(TentativaExtremidade.ocorreu(new Point(-100, 50), -4, 0, telas));
        assertTrue(TentativaExtremidade.ocorreu(new Point(99, 50), 3, 0, telas));
        assertTrue(TentativaExtremidade.ocorreu(new Point(20, 0), 0, -2, telas));
        assertFalse(TentativaExtremidade.ocorreu(new Point(-1, 50), 3, 0, telas));
        assertFalse(TentativaExtremidade.ocorreu(new Point(50, 50), 2, 0, telas));
        assertFalse(TentativaExtremidade.ocorreu(new Point(50, 50), 0, 0, telas));
    }

    @Test public void naoAvisaAoPassarDiagonalmenteParaOutraTela() {
        List<Rectangle> diagonais = List.of(new Rectangle(0, 0, 100, 100),
                new Rectangle(100, 100, 100, 100));
        assertFalse(TentativaExtremidade.ocorreu(new Point(99, 99), 1, 1, diagonais));
    }
}
