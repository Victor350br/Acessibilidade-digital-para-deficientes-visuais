package com.mycompany.digital_acess_project.view;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.*;

public class InterfaceSwingTest {
    @Test
    public void percursoDeFocoTemQuatroControlesETextoCabeNaJanela() throws Exception {
        Assume.assumeFalse(GraphicsEnvironment.isHeadless());
        SwingUtilities.invokeAndWait(() -> {
            mainTela tela = new mainTela();
            tela.setAutoRequestFocus(false);
            tela.setLocation(-30_000, -30_000);
            try {
                tela.getVolume_slide().setValue(100);
                tela.atualizarVolume();
                tela.anunciarEstado("Assistência ativa",
                        "Ctrl + Alt + A<br>As alterações valem até fechar o programa.");
                tela.setVisible(true);
                tela.validate();
                if ("2".equals(System.getProperty("sun.java2d.uiScale"))
                        && System.getProperty("os.name").startsWith("Windows")) {
                    assertEquals("A janela precisa estar na escala de 200%.", 2.0,
                            tela.getGraphicsConfiguration().getDefaultTransform().getScaleX(), 0.01);
                }

                var controles = Set.of(tela.getVolume_slide(), tela.getCheckBox_beepEmition(),
                        tela.getCheckBox_localMouse(), tela.getBtnConfiguracoes(), tela.getBtnAjuda());
                var politica = tela.getFocusTraversalPolicy();
                var percurso = new LinkedHashSet<Component>();
                Component primeiro = politica.getFirstComponent(tela);
                Component atual = primeiro;
                do {
                    assertNotNull("A ordem de Tab precisa formar um ciclo.", atual);
                    assertTrue("A ordem de Tab não pode repetir um controle antes de completar o ciclo.",
                            percurso.add(atual));
                    Component proximo = politica.getComponentAfter(tela, atual);
                    assertNotNull(proximo);
                    assertSame("Shift+Tab deve retornar ao controle anterior.", atual,
                            politica.getComponentBefore(tela, proximo));
                    atual = proximo;
                } while (atual != primeiro);
                assertEquals("Somente os cinco controles da janela entram no ciclo de Tab.", controles, percurso);

                for (JComponent controle : controles) verificarEspaco(tela, controle);
                JLabel rotuloVolume = (JLabel) java.util.Arrays.stream(
                                tela.getVolume_slide().getParent().getComponents())
                        .filter(c -> c instanceof JLabel label && label.getLabelFor() == tela.getVolume_slide())
                        .findFirst().orElseThrow();
                verificarEspaco(tela, rotuloVolume);
                verificarEspaco(tela, tela.getLabelDescription());
            } finally {
                tela.dispose();
            }
        });
    }

    @Test
    public void controlesTemPapelNomeESelecaoVisivelAmpliada() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            mainTela tela = new mainTela();
            try {
                for (var caixa : new javax.swing.JCheckBox[]{
                        tela.getCheckBox_localMouse(), tela.getCheckBox_beepEmition()}) {
                    assertEquals(javax.accessibility.AccessibleRole.CHECK_BOX,
                            caixa.getAccessibleContext().getAccessibleRole());
                    assertTrue(caixa.getIcon().getIconWidth() >= 24);
                    assertNotNull(caixa.getAccessibleContext().getAccessibleDescription());
                    caixa.doClick();
                    assertTrue(caixa.getAccessibleContext().getAccessibleStateSet()
                            .contains(javax.accessibility.AccessibleState.CHECKED));
                }
                assertEquals(javax.accessibility.AccessibleRole.PUSH_BUTTON,
                        tela.getBtnConfiguracoes().getAccessibleContext().getAccessibleRole());
            } finally { tela.dispose(); }
        });
    }

    @Test
    public void f1AbreAjudaComExemplosEEscapeFecha() throws Exception {
        Assume.assumeFalse(GraphicsEnvironment.isHeadless());
        SwingUtilities.invokeAndWait(() -> {
            mainTela tela = new mainTela();
            var erro = new java.util.concurrent.atomic.AtomicReference<Throwable>();
            var amostras = new java.util.ArrayList<com.mycompany.digital_acess_project.model.ElementoDetectado.Tipo>();
            tela.getBtnAjuda().addActionListener(e -> Instrucoes.mostrar(tela, "Y", amostras::add));
            javax.swing.Timer inspecionar = new javax.swing.Timer(100, e -> {
                javax.swing.JDialog dialogo = java.util.Arrays.stream(tela.getOwnedWindows())
                        .filter(w -> w instanceof javax.swing.JDialog && w.isShowing())
                        .map(w -> (javax.swing.JDialog) w).findFirst().orElse(null);
                if (dialogo == null) return;
                ((javax.swing.Timer)e.getSource()).stop();
                try {
                    assertTrue(Instrucoes.texto("Y").contains("Ctrl Alt Y"));
                    assertTrue(dialogo.isModal());
                    var acoes = (javax.swing.JPanel)((java.awt.BorderLayout)dialogo.getContentPane()
                            .getLayout()).getLayoutComponent(java.awt.BorderLayout.SOUTH);
                    for (int i = 0; i < 3; i++) ((javax.swing.JButton)acoes.getComponent(i)).doClick(0);
                    assertEquals(3, amostras.size());
                    var raiz = dialogo.getRootPane();
                    Object acao = raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                            .get(javax.swing.KeyStroke.getKeyStroke("ESCAPE"));
                    assertNotNull(acao);
                    raiz.getActionMap().get(acao).actionPerformed(
                            new java.awt.event.ActionEvent(raiz, 0, "ESCAPE"));
                    assertFalse(dialogo.isDisplayable());
                } catch (Throwable falha) { erro.set(falha); dialogo.dispose(); }
            });
            inspecionar.start();
            javax.swing.Timer limite = new javax.swing.Timer(5000, e -> {
                erro.set(new AssertionError("Ajuda não abriu ou não fechou."));
                for (java.awt.Window w : tela.getOwnedWindows()) w.dispose();
            });
            limite.setRepeats(false); limite.start();
            try {
                assertTrue(tela.getTitle().contains("F1"));
                Object id = tela.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                        .get(javax.swing.KeyStroke.getKeyStroke("F1"));
                assertNotNull(id);
                tela.getRootPane().getActionMap().get(id).actionPerformed(
                        new java.awt.event.ActionEvent(tela, 0, "F1"));
                if (erro.get() != null) throw new AssertionError(erro.get());
            } finally { inspecionar.stop(); limite.stop(); tela.dispose(); }
        });
    }

    private static void verificarEspaco(mainTela tela, JComponent componente) {
        var preferido = componente.getPreferredSize();
        String nome = componente.getAccessibleContext().getAccessibleName();
        assertTrue(nome + " precisa de largura para todo o texto.",
                componente.getWidth() >= preferido.width || componente instanceof JSlider);
        assertTrue(nome + " precisa ter altura legível.", componente.getHeight() >= preferido.height);
        var conteudo = tela.getContentPane();
        assertTrue(nome + " ultrapassa os limites da janela.",
                new java.awt.Rectangle(conteudo.getSize()).contains(
                                SwingUtilities.convertRectangle(componente.getParent(), componente.getBounds(), conteudo)));
    }

    @Test
    public void volumeTemRotuloAssociadoEEstadoTemNomeAcessivel() throws Exception {
        Assume.assumeFalse(GraphicsEnvironment.isHeadless());
        SwingUtilities.invokeAndWait(() -> {
            mainTela tela = new mainTela();
            try {
                var volume = tela.getVolume_slide();
                assertEquals("Volume dos sinais", volume.getAccessibleContext().getAccessibleName());
                volume.setValue(47);
                tela.atualizarVolume();
                boolean rotuloAssociado = java.util.Arrays.stream(volume.getParent().getComponents())
                        .filter(JLabel.class::isInstance).map(JLabel.class::cast)
                        .anyMatch(label -> label.getLabelFor() == volume && label.getText().contains("47%"));
                assertTrue(rotuloAssociado);
                tela.anunciarEstado("Assistência ativa", "Ctrl + Alt + A<br>Preferências locais");
                assertEquals("Assistência ativa. Ctrl + Alt + A. Preferências locais",
                        tela.getLabelDescription().getAccessibleContext().getAccessibleName());
                assertTrue(tela.getBtnConfiguracoes().isFocusable());
            } finally {
                tela.dispose();
            }
        });
    }
}
