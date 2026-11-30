package com.mycompany.digital_acess_project.model;

import java.awt.Rectangle;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

import static org.junit.Assert.*;

public class OrientacaoTest {
    @Test
    public void silenciaDepoisDe200MsERetomaNoPrimeiroMovimento() {
        Orientacao orientacao = new Orientacao();
        assertFalse(orientacao.deveTocar(1, 1, 0));
        assertTrue(orientacao.deveTocar(1, 2, ms(50)));
        assertTrue(orientacao.deveTocar(1, 2, ms(249)));
        assertFalse(orientacao.deveTocar(1, 2, ms(250)));
        assertTrue(orientacao.deveTocar(2, 2, ms(251)));
        orientacao.reiniciar();
        assertFalse(orientacao.deveTocar(2, 2, ms(252)));
    }

    @Test
    public void mapeiaExtremosIncluindoMonitorComOrigemNegativa() {
        Beep beep = new Beep(50);
        Rectangle area = new Rectangle(-100, -50, 101, 51);
        beep.atualizarFrequencia(new PosicaoMouse(-100, -50), area);
        assertEquals(1200, beep.getFrequencia(), 0.001);
        assertEquals(-1, beep.getPanEstereo(), 0.001);
        beep.atualizarFrequencia(new PosicaoMouse(0, 0), area);
        assertEquals(400, beep.getFrequencia(), 0.001);
        assertEquals(1, beep.getPanEstereo(), 0.001);
    }

    private static long ms(long valor) {
        return TimeUnit.MILLISECONDS.toNanos(valor);
    }
}
