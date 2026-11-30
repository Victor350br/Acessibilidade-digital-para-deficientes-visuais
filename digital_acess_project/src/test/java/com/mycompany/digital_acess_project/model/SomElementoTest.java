package com.mycompany.digital_acess_project.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class SomElementoTest {
    @Test
    public void avisoIndicaLadoERepeteMaisRapidoADireita() {
        double[][] esquerda = SomElemento.gerar(ElementoDetectado.Tipo.BOTAO, 800, -1, 0.5);
        double[][] direita = SomElemento.gerar(ElementoDetectado.Tipo.BOTAO, 800, 1, 0.5);
        assertTrue(energia(esquerda[0], 10, 25) > energia(esquerda[1], 10, 25));
        assertTrue(energia(direita[1], 10, 25) > energia(direita[0], 10, 25));
        assertEquals(720, SomElemento.intervaloMs(-1));
        assertEquals(280, SomElemento.intervaloMs(1));
        assertEquals(500, SomElemento.intervaloMs(0));
    }
    @Test
    public void osTresAvisosTemDuracoesERitmosDistintos() {
        double[][] clicavel = SomElemento.gerar(ElementoDetectado.Tipo.BOTAO, 800, 0, 0.5);
        double[][] link = SomElemento.gerar(ElementoDetectado.Tipo.LINK, 800, 0, 0.5);
        double[][] campo = SomElemento.gerar(ElementoDetectado.Tipo.CAMPO_TEXTO, 800, 0, 0.5);
        double[][] imagem = SomElemento.gerar(ElementoDetectado.Tipo.IMAGEM, 800, 0, 0.5);
        assertEquals(2646, clicavel[0].length);
        assertEquals(5071, campo[0].length);
        assertEquals(6174, imagem[0].length);
        assertArrayEquals(clicavel[0], link[0], 0.000001);
        assertTrue(energia(campo[0], 10, 25) > 0.1);
        assertTrue(energia(campo[0], 45, 70) < energia(campo[0], 10, 25) * 0.05);
        assertTrue(energia(campo[0], 88, 103) > 0.1);
        assertTrue(energia(imagem[0], 80, 110) > 0.1);
        assertTrue(energia(clicavel[0], 10, 25) > 0.1);
        assertEquals(0, clicavel[0][0], 0.000001);
        assertEquals(0, campo[0][campo[0].length - 1], 0.001);
        assertEquals(0, imagem[0][imagem[0].length - 1], 0.001);
    }

    private static double energia(double[] sinal, int inicioMs, int fimMs) {
        double total = 0;
        for (int i = inicioMs * 44100 / 1000; i < fimMs * 44100 / 1000; i++) {
            total += sinal[i] * sinal[i];
        }
        return total;
    }
}
