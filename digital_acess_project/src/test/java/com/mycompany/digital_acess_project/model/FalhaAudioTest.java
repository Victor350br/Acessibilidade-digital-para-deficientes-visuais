package com.mycompany.digital_acess_project.model;

import java.io.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FalhaAudioTest {
    @Test public void indisponibilidadePersistenteNaoRepeteMensagem() throws Exception {
        var metodo = Beep.class.getDeclaredMethod("aguardarDispositivo", Exception.class);
        metodo.setAccessible(true);
        var dados = new ByteArrayOutputStream();
        PrintStream original = System.err;
        try (var captura = new PrintStream(dados)) {
            System.setErr(captura);
            Beep beep = new Beep(0);
            for (int i=0; i<3; i++) metodo.invoke(beep, new IllegalArgumentException("dispositivo ausente"));
        } finally { System.setErr(original); }
        assertEquals(1, dados.toString().lines().filter(s -> s.contains("dispositivo ausente")).count());
    }
}
