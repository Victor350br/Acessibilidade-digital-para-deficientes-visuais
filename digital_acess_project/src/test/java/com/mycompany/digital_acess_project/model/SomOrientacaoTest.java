package com.mycompany.digital_acess_project.model;

import java.util.Arrays;
import org.junit.Test;

import static org.junit.Assert.*;

public class SomOrientacaoTest {
    private static final int TRECHO = 441;

    @Test
    public void trechosConsecutivosEquivalemAoMesmoSomContinuo() {
        var som = new SomOrientacao();
        double[][] primeiro = som.renderizar(815, 0.35, 0.4, TRECHO);
        double[][] segundo = som.renderizar(815, 0.35, 0.4, TRECHO);
        double[][] inteiro = new SomOrientacao().renderizar(815, 0.35, 0.4, 2 * TRECHO);

        for (int canal = 0; canal < 2; canal++) {
            assertArrayEquals(Arrays.copyOfRange(inteiro[canal], 0, TRECHO), primeiro[canal], 1e-9);
            assertArrayEquals(Arrays.copyOfRange(inteiro[canal], TRECHO, 2 * TRECHO), segundo[canal], 1e-9);
            assertTrue("O segundo trecho continua audível junto à emenda.",
                    energia(Arrays.copyOf(segundo[canal], 60)) > 0.001);
        }
    }

    @Test
    public void conservaTomGraveEmbaixoAgudoEmCimaEBalancoEstereo() {
        var som = new SomOrientacao();
        double[][] baixo = som.renderizar(400, -1, 1, 4410);
        assertTrue(potenciaEm(baixo[0], 400) > 20 * potenciaEm(baixo[0], 1200));
        assertTrue(energia(baixo[0]) > energia(baixo[1]));

        double[][] cima = som.renderizar(1200, 1, 0, 4410);
        assertTrue(potenciaEm(cima[1], 1200) > 20 * potenciaEm(cima[1], 400));
        assertTrue(energia(cima[1]) > energia(cima[0]));
    }

    @Test
    public void encerraComTransicaoAteSilencioERetomaDoInicioDoSom() {
        var som = new SomOrientacao();
        som.renderizar(800, 0, 0.5, TRECHO);
        double[][] fim = som.encerrar();
        assertNotNull(fim);
        for (double[] canal : fim) {
            assertTrue(energia(canal) > 0);
            assertEquals(0, canal[canal.length - 1], 1e-9);
        }
        assertNull(som.encerrar());
        assertArrayEquals(new SomOrientacao().renderizar(800, 0, 0.5, TRECHO)[0],
                som.renderizar(800, 0, 0.5, TRECHO)[0], 1e-9);
    }

    private static double energiaNoIntervalo(double[] amostras, int inicioMs, int fimMs) {
        return energia(Arrays.copyOfRange(amostras, inicioMs * 44100 / 1000, fimMs * 44100 / 1000));
    }

    private static double energia(double[] amostras) {
        return Arrays.stream(amostras).map(v -> v * v).sum();
    }

    private static double potenciaEm(double[] amostras, int hz) {
        double real = 0;
        double imaginaria = 0;
        for (int i = amostras.length / 2; i < amostras.length; i++) {
            double fase = 2 * Math.PI * hz * i / 44100;
            real += amostras[i] * Math.cos(fase);
            imaginaria += amostras[i] * Math.sin(fase);
        }
        return real * real + imaginaria * imaginaria;
    }
}
