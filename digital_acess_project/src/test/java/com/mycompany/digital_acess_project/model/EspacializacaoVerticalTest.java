package com.mycompany.digital_acess_project.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class EspacializacaoVerticalTest {
    @Test public void componenteBinauralVerticalMudaMesmoComTomFundamentalFixo() {
        double[] impulso = new double[128];
        impulso[0] = 1;
        double[][] cima = new EspacializacaoVertical.FiltroContinuo().filtrar(impulso, 0, 0);
        double[][] baixo = new EspacializacaoVertical.FiltroContinuo().filtrar(impulso, 0, 1);
        double[][] esquerda = new EspacializacaoVertical.FiltroContinuo().filtrar(impulso, -1, 0.5);
        double[][] direita = new EspacializacaoVertical.FiltroContinuo().filtrar(impulso, 1, 0.5);
        assertFalse(java.util.Arrays.equals(cima[0], baixo[0]));
        assertArrayEquals(esquerda[0], direita[1], 0.000001);
        assertArrayEquals(esquerda[1], direita[0], 0.000001);
        assertTrue(energia(direita[1]) > energia(direita[0]));
    }

    private double energia(double[] amostras) {
        return java.util.Arrays.stream(amostras).map(a -> a * a).sum();
    }
}
