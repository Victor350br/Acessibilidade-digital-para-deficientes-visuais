package com.mycompany.digital_acess_project.platform;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.*;

public class IntegracaoWindowsTest {
    @Test(timeout = 20_000)
    public void reconheceControlesVisiveisNaBarraDeTarefasDoWindows() throws Exception {
        Assume.assumeTrue(AuxiliarWindows.disponivelNoSistema() && !java.awt.GraphicsEnvironment.isHeadless());
        String consulta = """
            $ErrorActionPreference = 'Stop'
            $interop = Join-Path (Get-Location) 'target/uia-interop/NativeUIA.Interop.dll'
            Add-Type -Path $interop
            $source = @'
            using System;
            using System.Runtime.InteropServices;
            using NativeUIA;
            public static class PontosBarra {
                [DllImport("user32.dll")] static extern IntPtr SetThreadDpiAwarenessContext(IntPtr context);
                public static void Listar() {
                    SetThreadDpiAwarenessContext(new IntPtr(-4));
                    var client = (IUIAutomation)Activator.CreateInstance(Type.GetTypeFromCLSID(
                        new Guid("E22AD333-B25F-460C-83D0-0581107395C9")));
                    var roots = client.GetRootElement().FindAll((TreeScope)2, client.CreateTrueCondition());
                    for (int i = 0; i < roots.Length; i++) {
                        var root = roots.GetElement(i);
                        if (root.CurrentClassName != "Shell_TrayWnd") continue;
                        var buttons = root.FindAll((TreeScope)4, client.CreatePropertyCondition(30003, 50000));
                        for (int j = 0; j < buttons.Length; j++) {
                            var button = buttons.GetElement(j);
                            var area = button.CurrentBoundingRectangle;
                            if (button.CurrentIsOffscreen != 0 || button.CurrentIsEnabled == 0
                                || area.right - area.left < 4 || area.bottom <= area.top) continue;
                            int x = (area.left + area.right) / 2, y = (area.top + area.bottom) / 2;
                            var hit = client.ElementFromPoint(new tagPOINT { x = x, y = y });
                            if (hit.CurrentProcessId == root.CurrentProcessId) Console.WriteLine(x + " " + y);
                        }
                    }
                }
            }
            '@
            Add-Type -TypeDefinition $source -ReferencedAssemblies $interop
            [PontosBarra]::Listar()
            """;
        String argumento = Base64.getEncoder().encodeToString(consulta.getBytes(StandardCharsets.UTF_16LE));
        Process processo = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Mta",
                "-EncodedCommand", argumento).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try {
            assertTrue("A enumeração da barra de tarefas excedeu o tempo limite.", processo.waitFor(9, TimeUnit.SECONDS));
            assertEquals(0, processo.exitValue());
            var pontos = processo.inputReader(StandardCharsets.US_ASCII).lines()
                    .filter(linha -> linha.matches("-?[0-9]+ -?[0-9]+")).distinct().toList();
            Assume.assumeTrue("A barra de tarefas está oculta ou não expôs botões visíveis.", !pontos.isEmpty());
            try (var auxiliar = new AuxiliarWindows("elementos")) {
                for (String ponto : pontos) {
                    String resposta = auxiliar.consultar("0 " + ponto);
                    assertNotNull("O auxiliar encerrou em " + ponto, resposta);
                    assertTrue("Controle da barra em " + ponto + " retornou " + resposta, resposta.startsWith("BOTAO "));
                }
            }
            try (var auxiliar = new AuxiliarWindows("elementos2")) {
                int nomes = 0;
                for (String ponto : pontos) {
                    String resposta = auxiliar.consultar("0 " + ponto);
                    assertTrue(resposta, resposta.startsWith("BOTAO "));
                    String[] campos = resposta.split("\t", -1);
                    assertEquals("Metadados não podem alterar o protocolo do tipo.", 3, campos.length);
                    String nome = new String(Base64.getDecoder().decode(campos[1]), StandardCharsets.UTF_8);
                    if (!nome.isBlank()) nomes++;
                    assertFalse(campos[2].isBlank());
                }
                assertTrue("O Windows deve fornecer ao menos um nome de botão.", nomes > 0);
            }
            System.out.printf("Controles validados na barra de tarefas: %d/%d%n", pontos.size(), pontos.size());
        } finally {
            if (processo.isAlive()) processo.destroyForcibly();
        }
    }

    @Test
    public void novoAtalhoOcupadoNaoLiberaAtalhoAnterior() throws Exception {
        Assume.assumeTrue(AuxiliarWindows.disponivelNoSistema() && !java.awt.GraphicsEnvironment.isHeadless());
        try (var primeiro = new AuxiliarWindows("atalho");
             var segundo = new AuxiliarWindows("atalho")) {
            String reservada = null;
            String disponivel = null;
            for (String letra : new String[]{"Z", "Y", "X", "W", "V"}) {
                if (reservada == null) {
                    if ("OK".equals(primeiro.consultar(letra))) reservada = letra;
                } else if ("OK".equals(segundo.consultar(letra))) {
                    disponivel = letra;
                    break;
                }
            }
            assertNotNull("A primeira instância precisa obter uma combinação livre.", reservada);
            assertNotNull("A segunda instância precisa obter outra combinação livre.", disponivel);
            assertEquals("OCUPADO", segundo.consultar(reservada));
            assertEquals("OCUPADO", primeiro.consultar(disponivel));
        }
    }

    @Test
    public void auxiliarDeElementosRespondeNoDesktop() throws Exception {
        Assume.assumeTrue(AuxiliarWindows.disponivelNoSistema() && !java.awt.GraphicsEnvironment.isHeadless());
        try (var auxiliar = new AuxiliarWindows("elementos")) {
            String resposta = auxiliar.consultar(Long.toString(ProcessHandle.current().pid()));
            assertNotNull("O auxiliar encerrou sem responder.", resposta);
            assertTrue(resposta, resposta.matches("NEUTRO|SWING|(BOTAO|LINK|CAMPO_TEXTO|IMAGEM) [-.0-9]+"));
        }
    }

    @Test(timeout = 5000)
    public void capturadorDeMovimentoBrutoIniciaNoDesktop() throws Exception {
        Assume.assumeTrue(AuxiliarWindows.disponivelNoSistema() && !java.awt.GraphicsEnvironment.isHeadless());
        try (var auxiliar = new AuxiliarWindows("borda")) {
            assertEquals("TELAS", auxiliar.ler());
            String tela = auxiliar.ler();
            assertTrue(tela, tela.matches("T -?[0-9]+ -?[0-9]+ [1-9][0-9]* [1-9][0-9]*"));
            while (!"FIM".equals(tela) && tela != null) tela = auxiliar.ler();
            assertEquals("FIM", tela);
            assertEquals("PRONTO", auxiliar.ler());
            assertTrue(auxiliar.ativo());
        }
    }

    @Test(timeout = 4000)
    public void monitorDeFalaIniciaNoWindows() throws Exception {
        Assume.assumeTrue(AuxiliarWindows.disponivelNoSistema());
        try (var auxiliar = new AuxiliarWindows("fala")) {
            assertEquals("PRONTO", auxiliar.ler());
            assertTrue(auxiliar.ativo());
        }
    }
}
