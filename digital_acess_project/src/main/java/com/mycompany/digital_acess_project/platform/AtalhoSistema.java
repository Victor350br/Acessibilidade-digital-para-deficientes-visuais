package com.mycompany.digital_acess_project.platform;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingUtilities;

public final class AtalhoSistema implements AutoCloseable, NativeKeyListener {
    public enum Resultado { OK, OCUPADO, INDISPONIVEL }

    private final Runnable alternar;
    private volatile AuxiliarWindows auxiliar;
    private volatile CompletableFuture<Resultado> resposta;
    private volatile String letra;
    private int teclaPressionada = -1;
    private boolean hookRegistrado;

    public AtalhoSistema(Runnable alternar) {
        this.alternar = alternar;
    }

    public Resultado registrar(String novaLetra) {
        if (AuxiliarLinux.disponivelNoSistema() && AuxiliarLinux.sessaoWayland()) return Resultado.INDISPONIVEL;
        if (!AuxiliarWindows.disponivelNoSistema()) {
            try {
                if (!hookRegistrado) {
                    Logger.getLogger(GlobalScreen.class.getPackageName()).setLevel(Level.OFF);
                    GlobalScreen.registerNativeHook();
                    GlobalScreen.addNativeKeyListener(this);
                    hookRegistrado = true;
                }
                letra = novaLetra;
                return Resultado.OK;
            } catch (NativeHookException | LinkageError e) {
                return Resultado.INDISPONIVEL;
            }
        }

        try {
            if (auxiliar == null || !auxiliar.ativo()) {
                auxiliar = new AuxiliarWindows("atalho");
                AuxiliarWindows atual = auxiliar;
                Thread.startVirtualThread(() -> receber(atual));
            }
            var pendente = new CompletableFuture<Resultado>();
            resposta = pendente;
            auxiliar.enviar(novaLetra);
            return pendente.get(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            close();
            return Resultado.INDISPONIVEL;
        } catch (IOException | ExecutionException | TimeoutException e) {
            close();
            return Resultado.INDISPONIVEL;
        }
    }

    private void receber(AuxiliarWindows origem) {
        try {
            String linha;
            while ((linha = origem.ler()) != null) {
                if ("ACIONADO".equals(linha)) {
                    SwingUtilities.invokeLater(alternar);
                } else {
                    var atual = resposta;
                    if (atual != null) atual.complete(switch (linha) {
                        case "OK" -> Resultado.OK;
                        case "OCUPADO" -> Resultado.OCUPADO;
                        default -> Resultado.INDISPONIVEL;
                    });
                }
            }
        } catch (IOException e) {
            // A conexão encerrou enquanto o auxiliar era consultado.
        } finally {
            var atual = resposta;
            if (origem == auxiliar && atual != null) atual.complete(Resultado.INDISPONIVEL);
            origem.close();
        }
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent evento) {
        int modificadores = evento.getModifiers();
        boolean ctrlAlt = (modificadores & NativeKeyEvent.CTRL_MASK) != 0
                && (modificadores & NativeKeyEvent.ALT_MASK) != 0;
        int tecla = evento.getKeyCode();
        if (ctrlAlt && teclaPressionada == -1 && letra != null
                && letra.equalsIgnoreCase(NativeKeyEvent.getKeyText(tecla))) {
            teclaPressionada = tecla;
            SwingUtilities.invokeLater(alternar);
        }
    }

    @Override
    public void nativeKeyReleased(NativeKeyEvent evento) {
        if (evento.getKeyCode() == teclaPressionada) teclaPressionada = -1;
    }

    @Override
    public void close() {
        if (auxiliar != null) {
            auxiliar.close();
            auxiliar = null;
        }
        if (hookRegistrado) {
            GlobalScreen.removeNativeKeyListener(this);
            try {
                GlobalScreen.unregisterNativeHook();
            } catch (NativeHookException e) {
                System.err.println("Não foi possível liberar o atalho: " + e.getMessage());
            }
            hookRegistrado = false;
        }
    }
}
