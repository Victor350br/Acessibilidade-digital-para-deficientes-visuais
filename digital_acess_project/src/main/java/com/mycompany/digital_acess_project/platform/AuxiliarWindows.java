package com.mycompany.digital_acess_project.platform;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class AuxiliarWindows implements AutoCloseable {
    private final Process processo;
    private final BufferedReader entrada;
    private final BufferedWriter saida;

    AuxiliarWindows(String modo) throws IOException {
        processo = new ProcessBuilder(executavel().toString(), modo)
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        entrada = processo.inputReader(StandardCharsets.US_ASCII);
        saida = processo.outputWriter(StandardCharsets.US_ASCII);
    }

    static boolean disponivelNoSistema() {
        return System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    private static synchronized Path executavel() throws IOException {
        var url = AuxiliarWindows.class.getResource("/windows/AcessibilidadeWindows.exe");
        if (url == null) {
            throw new IOException("Execute a compilação Maven para preparar o auxiliar do Windows.");
        }
        // O Windows mantém o executável em uso bloqueado durante a execução.
        // Execute a cópia temporária para permitir compilar pelo VS Code com o app aberto.
        if (extraido == null) {
            String id = Long.toUnsignedString(java.util.concurrent.ThreadLocalRandom.current().nextLong(), 36);
            Path temporario = Path.of(System.getProperty("java.io.tmpdir"),
                    "acessibilidade-windows-" + ProcessHandle.current().pid() + "-" + id + ".exe");
            try (var origem = url.openStream();
                 var destino = Files.newOutputStream(temporario, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                temporario.toFile().deleteOnExit();
                origem.transferTo(destino);
            }
            extraido = temporario;
        }
        return extraido;
    }

    private static Path extraido;

    void enviar(String comando) throws IOException {
        saida.write(comando);
        saida.newLine();
        saida.flush();
    }

    String ler() throws IOException {
        return entrada.readLine();
    }

    String consultar(String comando) throws IOException, InterruptedException {
        enviar(comando);
        FutureTask<String> resposta = new FutureTask<>(this::ler);
        Thread.startVirtualThread(resposta);
        try {
            return resposta.get(1200, TimeUnit.MILLISECONDS);
        } catch (ExecutionException | TimeoutException e) {
            close();
            throw new IOException("O auxiliar de identificação não respondeu.", e);
        } catch (InterruptedException e) {
            close();
            throw e;
        }
    }

    boolean ativo() {
        return processo.isAlive();
    }

    @Override
    public void close() {
        processo.destroyForcibly();
    }
}
