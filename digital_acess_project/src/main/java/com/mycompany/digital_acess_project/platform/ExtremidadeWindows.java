package com.mycompany.digital_acess_project.platform;

import com.mycompany.digital_acess_project.model.TentativaExtremidade;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Recebe movimento bruto do mouse sem capturar foco de outros programas. */
public final class ExtremidadeWindows implements AutoCloseable {
    private AuxiliarWindows auxiliar;
    private boolean encerrado;

    public ExtremidadeWindows(Runnable aviso) {
        Thread leitor = new Thread(() -> escutar(aviso), "mouse-bruto-windows");
        leitor.setDaemon(true);
        leitor.start();
    }

    private void escutar(Runnable aviso) {
        try {
            try (var processo = new AuxiliarWindows("borda")) {
                synchronized (this) {
                    if (encerrado) return;
                    auxiliar = processo;
                }
                lerMovimentos(processo, aviso);
            }
        } catch (IOException e) {
            synchronized (this) {
                if (!encerrado) System.err.println("Movimento bruto do mouse indisponível: " + e.getMessage());
            }
        } finally {
            close();
        }
    }

    private static void lerMovimentos(AuxiliarWindows processo, Runnable aviso) throws IOException {
            String linha;
            List<Rectangle> telas = List.of();
            List<Rectangle> recebidas = new ArrayList<>();
            while ((linha = processo.ler()) != null) {
                if (linha.equals("TELAS")) recebidas.clear();
                if (linha.equals("FIM")) telas = List.copyOf(recebidas);
                String[] partes = linha.split(" ");
                if (partes.length != 5) continue;
                try {
                    int x = Integer.parseInt(partes[1]);
                    int y = Integer.parseInt(partes[2]);
                    int a = Integer.parseInt(partes[3]);
                    int b = Integer.parseInt(partes[4]);
                    if ("T".equals(partes[0])) recebidas.add(new Rectangle(x, y, a, b));
                    if ("M".equals(partes[0]) && TentativaExtremidade.ocorreu(new Point(x, y), a, b, telas)) aviso.run();
                } catch (NumberFormatException ignored) {
                    // Pacote de entrada incompleto do sistema operacional.
                }
            }
    }

    @Override public synchronized void close() {
        encerrado = true;
        AuxiliarWindows processo = auxiliar;
        if (processo != null) {
            auxiliar = null;
            processo.close();
        }
    }
}
