package com.mycompany.digital_acess_project.platform;

import com.mycompany.digital_acess_project.model.ElementoDetectado;
import com.mycompany.digital_acess_project.model.ElementoDetectado.Tipo;
import java.awt.Component;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Window;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.accessibility.AccessibleRole;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

public final class DetectarElementos implements AutoCloseable {
    private final Window janelaPrincipal;
    private AuxiliarWindows auxiliar;
    private AuxiliarLinux auxiliarLinux;
    private long tentarNovamente;

    public DetectarElementos(Window janelaPrincipal) {
        this.janelaPrincipal = janelaPrincipal;
    }

    public ElementoDetectado detectar(Point ponto) throws InterruptedException {
        if (AuxiliarLinux.disponivelNoSistema()) {
            // Swing exposes our own controls even without the optional Java ATK bridge.
            ElementoDetectado proprio = detectarSwing(ponto, true);
            if (proprio != null) return proprio;
            return detectarLinux(ponto);
        }
        if (!AuxiliarWindows.disponivelNoSistema()) {
            return detectarSwing(ponto, true);
        }

        try {
            if (auxiliar == null) {
                if (tentarNovamente != 0 && System.nanoTime() - tentarNovamente < 0) return null;
                auxiliar = new AuxiliarWindows("elementos2");
            }
            String resposta = auxiliar.consultar(Long.toString(ProcessHandle.current().pid()));
            if (resposta == null) throw new IOException("Auxiliar de elementos encerrado.");
            var ponteiro = MouseInfo.getPointerInfo();
            if (ponteiro == null || !ponto.equals(ponteiro.getLocation())) return null;
            if ("SWING".equals(resposta)) {
                return detectarSwing(ponto, false);
            }
            return interpretar(resposta);
        } catch (IOException | IllegalArgumentException e) {
            close();
            tentarNovamente = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            return detectarSwing(ponto, true);
        }
    }

    private ElementoDetectado detectarLinux(Point ponto) throws InterruptedException {
        if (AuxiliarLinux.sessaoWayland()) return null;
        try {
            if (auxiliarLinux == null) {
                if (tentarNovamente != 0 && System.nanoTime() - tentarNovamente < 0) return null;
                auxiliarLinux = new AuxiliarLinux("elementos");
            }
            String resposta = auxiliarLinux.consultar(ponto.x + " " + ponto.y);
            if (resposta == null) throw new IOException("Auxiliar AT-SPI encerrado.");
            var ponteiro = MouseInfo.getPointerInfo();
            if (ponteiro == null || !ponto.equals(ponteiro.getLocation())) return null;
            return interpretar(resposta);
        } catch (IOException | IllegalArgumentException e) {
            close();
            tentarNovamente = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            System.err.println("Detecção AT-SPI indisponível: " + e.getMessage());
            return null;
        }
    }

    private ElementoDetectado interpretar(String resposta) {
        String[] metadados = resposta.split("\t", -1);
        String[] dados = metadados[0].split(" ", 2);
        if (dados.length != 2) return null;
        String nome = metadados.length > 1 ? new String(java.util.Base64.getDecoder().decode(metadados[1]),
                java.nio.charset.StandardCharsets.UTF_8) : "";
        String papel = metadados.length > 2 ? metadados[2] : "";
        return new ElementoDetectado(Tipo.valueOf(dados[0]), dados[1], nome, papel, true);
    }

    private ElementoDetectado detectarSwing(Point ponto, boolean somenteJanelaAtiva)
            throws InterruptedException {
        AtomicReference<ElementoDetectado> resultado = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                Window[] janelas = Window.getWindows();
                for (int i = janelas.length - 1; i >= 0; i--) {
                    Window janela = janelas[i];
                    if (janela != janelaPrincipal && janela.getOwner() != janelaPrincipal) continue;
                    if (!janela.isShowing() || somenteJanelaAtiva && !janela.isActive()
                            || !janela.getBounds().contains(ponto)
                            || !(janela instanceof RootPaneContainer raiz)) continue;
                    var conteudo = raiz.getContentPane();
                    Point local = new Point(ponto);
                    SwingUtilities.convertPointFromScreen(local, conteudo);
                    Component componente = SwingUtilities.getDeepestComponentAt(conteudo, local.x, local.y);
                    for (; componente != null && componente != conteudo; componente = componente.getParent()) {
                        Tipo tipo = tipoSwing(componente);
                        if (tipo != null) {
                            resultado.set(new ElementoDetectado(tipo,
                                    "swing:" + System.identityHashCode(componente),
                                    componente.getAccessibleContext().getAccessibleName(),
                                    componente.getAccessibleContext().getAccessibleRole().toDisplayString(), true));
                            return;
                        }
                    }
                    return;
                }
            });
        } catch (InvocationTargetException e) {
            System.err.println("Não foi possível identificar o controle Swing: " + e.getCause());
        }
        return resultado.get();
    }

    private Tipo tipoSwing(Component componente) {
        var contexto = componente.getAccessibleContext();
        if (contexto == null || !componente.isEnabled()) return null;
        var papel = contexto.getAccessibleRole();
        if (papel == AccessibleRole.PUSH_BUTTON || papel == AccessibleRole.TOGGLE_BUTTON
                || papel == AccessibleRole.CHECK_BOX || papel == AccessibleRole.RADIO_BUTTON) return Tipo.BOTAO;
        if (papel == AccessibleRole.HYPERLINK) return Tipo.LINK;
        if (papel == AccessibleRole.TEXT) return Tipo.CAMPO_TEXTO;
        if (papel == AccessibleRole.ICON) return Tipo.IMAGEM;
        return null;
    }

    @Override
    public void close() {
        if (auxiliarLinux != null) {
            auxiliarLinux.close();
            auxiliarLinux = null;
        }
        if (auxiliar != null) {
            auxiliar.close();
            auxiliar = null;
        }
    }
}
