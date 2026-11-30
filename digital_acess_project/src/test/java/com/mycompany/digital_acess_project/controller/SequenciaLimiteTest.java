package com.mycompany.digital_acess_project.controller;

import org.junit.Test;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static org.junit.Assert.*;

public class SequenciaLimiteTest {
    @Test
    public void emiteTresPulsosEDevolveASaidaAoFimDoTerceiro() {
        var sequencia = new SequenciaLimite();
        assertFalse(sequencia.ocupada(ms(0)));
        sequencia.iniciar(ms(10));

        assertTrue(sequencia.emitirSeDevido(ms(10)));
        assertFalse(sequencia.emitirSeDevido(ms(149)));
        assertTrue(sequencia.emitirSeDevido(ms(150)));
        assertFalse(sequencia.emitirSeDevido(ms(289)));
        assertTrue(sequencia.emitirSeDevido(ms(290)));
        assertTrue(sequencia.ocupada(ms(359)));
        assertFalse(sequencia.ocupada(ms(360)));
        assertFalse(sequencia.emitirSeDevido(ms(500)));
    }

    @Test
    public void cancelamentoDescartaTodoAvisoPendente() {
        var sequencia = new SequenciaLimite();
        sequencia.iniciar(ms(10));
        assertTrue(sequencia.emitirSeDevido(ms(10)));
        sequencia.cancelar();
        assertFalse(sequencia.ocupada(ms(25)));
        assertFalse(sequencia.emitirSeDevido(ms(150)));
        assertFalse(sequencia.emitirSeDevido(ms(290)));
    }

    private static long ms(int valor) {
        return MILLISECONDS.toNanos(valor);
    }
}
