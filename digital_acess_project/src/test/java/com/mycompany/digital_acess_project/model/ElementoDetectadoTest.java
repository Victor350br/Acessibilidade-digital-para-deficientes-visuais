package com.mycompany.digital_acess_project.model;
import org.junit.Test;
import static org.junit.Assert.*;
public class ElementoDetectadoTest {
    @Test public void atualizacaoDeNomeNaoReiniciaIdentidadeDoControle() {
        var a = new ElementoDetectado(ElementoDetectado.Tipo.BOTAO, "1.2", "Sair", "Button", true);
        var b = new ElementoDetectado(ElementoDetectado.Tipo.BOTAO, "1.2", "Sair do aplicativo", "Button", true);
        assertTrue(a.mesmoControle(b));
        assertFalse(a.mesmoControle(null));
        assertFalse(a.mesmoControle(new ElementoDetectado(ElementoDetectado.Tipo.BOTAO, "1.3")));
    }
}
