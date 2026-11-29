package com.mycompany.digital_acess_project.platform;

import java.io.IOException;
import java.util.function.Consumer;

public final class FluxoLinux implements AutoCloseable {
    private AuxiliarLinux auxiliar;
    private boolean encerrado;
    public FluxoLinux(String modo, Consumer<String> consumidor) {
        if (!AuxiliarLinux.disponivelNoSistema()) return;
        if (modo.equals("borda") && AuxiliarLinux.sessaoWayland()) return;
        Thread.startVirtualThread(() -> {
            try (var processo = new AuxiliarLinux(modo)) {
                synchronized(this) { if(encerrado) return; auxiliar = processo; }
                String linha;
                while ((linha = processo.ler()) != null) consumidor.accept(linha);
            } catch(IOException e) { if(!encerrado) System.err.println("Linux " + modo + ": " + e.getMessage()); }
            finally { close(); consumidor.accept("ENCERRADO"); }
        });
    }
    @Override public synchronized void close() {
        encerrado = true;
        if(auxiliar != null) { auxiliar.close(); auxiliar = null; }
    }
}
