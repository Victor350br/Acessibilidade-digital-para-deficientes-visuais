package com.mycompany.digital_acess_project.model;

import org.junit.Test;

import static org.junit.Assert.*;

public class ConfiguracaoAtalhoTest {
    @Test
    public void atalhoNormalizaUmaLetraERecusaTextoInteiro() {
        assertEquals("B", AtalhoGlobal.normalizarLetra(" b "));
        assertThrows(IllegalArgumentException.class, () -> AtalhoGlobal.normalizarLetra("Bola"));
        assertThrows(IllegalArgumentException.class, () -> AtalhoGlobal.normalizarLetra("9"));
    }

    @Test
    public void opcoesIndependentesEAtalhoPreservaEscolhas() {
        for (boolean orientar : new boolean[]{false, true}) {
            for (boolean identificar : new boolean[]{false, true}) {
                Configuracao c = new Configuracao(50, 50, orientar, identificar);
                assertEquals(orientar, c.isOrientacaoAtiva());
                assertEquals(identificar, c.isIdentificacaoAtiva());
                assertEquals(orientar || identificar, c.isAssistenciaAtiva());
                if (c.isAssistenciaAtiva()) {
                    assertFalse(c.alternarAssistencia());
                    assertFalse(c.isOrientacaoAtiva());
                    assertFalse(c.isIdentificacaoAtiva());
                    assertTrue(c.alternarAssistencia());
                    assertEquals(orientar, c.isOrientacaoAtiva());
                    assertEquals(identificar, c.isIdentificacaoAtiva());
                } else {
                    assertTrue(c.alternarAssistencia());
                    assertTrue(c.isOrientacaoAtiva());
                    assertTrue(c.isIdentificacaoAtiva());
                }
            }
        }
    }
}
