package com.mycompany.digital_acess_project.platform;

import java.io.IOException;
import java.util.function.Consumer;

/** Executa um auxiliar que publica mensagens até o encerramento do aplicativo. */
public final class FluxoWindows implements AutoCloseable {
    private AuxiliarWindows auxiliar;
    private boolean encerrado;

    public FluxoWindows(String modo, Consumer<String> tratarLinha) {
        if (!AuxiliarWindows.disponivelNoSistema()) return;
        Thread leitor = new Thread(() -> ler(modo, tratarLinha), "auxiliar-windows-" + modo);
        leitor.setDaemon(true);
        leitor.start();
    }

    private void ler(String modo, Consumer<String> tratarLinha) {
        try (var processo = new AuxiliarWindows(modo)) {
            synchronized (this) {
                if (encerrado) return;
                auxiliar = processo;
            }
            String linha;
            while ((linha = processo.ler()) != null) tratarLinha.accept(linha);
        } catch (IOException e) {
            synchronized (this) {
                if (!encerrado) System.err.println("Auxiliar do Windows (" + modo + "): " + e.getMessage());
            }
        } finally {
            close();
            tratarLinha.accept("ENCERRADO");
        }
    }

    @Override public synchronized void close() {
        encerrado = true;
        if (auxiliar != null) {
            auxiliar.close();
            auxiliar = null;
        }
    }
}
