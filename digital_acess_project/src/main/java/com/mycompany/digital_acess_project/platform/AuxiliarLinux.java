package com.mycompany.digital_acess_project.platform;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;
import java.util.concurrent.*;

/** Executa integrações Linux sem permissões administrativas. */
public final class AuxiliarLinux implements AutoCloseable {
    private final Process processo;
    private final BufferedReader entrada;
    private final BufferedWriter saida;

    public AuxiliarLinux(String modo) throws IOException {
        if (!disponivelNoSistema()) throw new IOException("Integração Linux indisponível.");
        if (!java.util.Set.of("elementos", "borda", "fala").contains(modo)) throw new IOException("Modo inválido.");
        var resource = AuxiliarLinux.class.getResourceAsStream("/linux/" + modo + ".py");
        if (resource == null) throw new IOException("Recompile para incluir o auxiliar Linux: " + modo);
        Path script = Files.createTempFile("acessibilidade-linux-", ".py");
        script.toFile().deleteOnExit();
        try (resource) { Files.copy(resource, script, StandardCopyOption.REPLACE_EXISTING); }
        processo = new ProcessBuilder("/usr/bin/python3", "-u", script.toString())
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        entrada = processo.inputReader(StandardCharsets.UTF_8);
        saida = processo.outputWriter(StandardCharsets.UTF_8);
    }

    public static boolean disponivelNoSistema() {
        return System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("linux");
    }

    public static boolean sessaoWayland() {
        String sessao = System.getenv("ACESSIBILIDADE_SESSAO");
        if (sessao != null) return !sessao.equals("x11");
        if ("x11".equalsIgnoreCase(System.getenv("XDG_SESSION_TYPE"))) return false;
        return "wayland".equalsIgnoreCase(System.getenv("XDG_SESSION_TYPE"))
                || System.getenv("WAYLAND_DISPLAY") != null && !System.getenv("WAYLAND_DISPLAY").isBlank();
    }

    public synchronized void enviar(String linha) throws IOException {
        saida.write(linha); saida.newLine(); saida.flush();
    }
    public String ler() throws IOException { return entrada.readLine(); }
    public String consultar(String linha) throws IOException, InterruptedException {
        enviar(linha);
        var tarefa = new FutureTask<String>(this::ler);
        Thread.startVirtualThread(tarefa);
        try { return tarefa.get(1200, TimeUnit.MILLISECONDS); }
        catch (ExecutionException | TimeoutException e) { close(); throw new IOException("Consulta Linux interrompida.", e); }
        catch (InterruptedException e) { close(); throw e; }
    }
    @Override public void close() { processo.destroy(); }
}
