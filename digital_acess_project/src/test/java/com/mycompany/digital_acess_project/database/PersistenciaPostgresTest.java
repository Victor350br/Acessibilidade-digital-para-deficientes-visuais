package com.mycompany.digital_acess_project.database;

import com.mycompany.digital_acess_project.controller.AcessibilidadeController;
import com.mycompany.digital_acess_project.dao.AtalhoGlobalDAO;
import com.mycompany.digital_acess_project.dao.ConfiguracaoDAO;
import com.mycompany.digital_acess_project.dao.TipoElementoInterfaceDAO;
import com.mycompany.digital_acess_project.model.AtalhoGlobal;
import com.mycompany.digital_acess_project.model.Beep;
import com.mycompany.digital_acess_project.model.Configuracao;
import com.mycompany.digital_acess_project.model.PosicaoMouse;
import com.mycompany.digital_acess_project.view.mainTela;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.*;

public class PersistenciaPostgresTest {
    @Test
    public void reabreJanelaComPreferenciasAlteradasPelosControles() throws Exception {
        validarBancoDescartavel();
        Assume.assumeFalse(GraphicsEnvironment.isHeadless());
        var dao = new ConfiguracaoDAO();
        assertNull("A base de teste deve estar vazia.", dao.buscarPrimeira());
        mainTela primeira = null;
        mainTela reaberta = null;
        try {
            primeira = abrirJanela();
            mainTela inicial = primeira;
            aguardar(() -> noSwing(() -> inicial.getVolume_slide().isEnabled()));
            noSwing(() -> {
                var selecaoAntes = inicial.getCheckBox_beepEmition().isSelected();
                int volumeAntes = inicial.getVolume_slide().getValue();
                javax.swing.Timer fecharAjuda = new javax.swing.Timer(100, evento -> {
                    for (java.awt.Window w : inicial.getOwnedWindows()) {
                        if (w instanceof javax.swing.JDialog d && d.isShowing()) {
                            ((javax.swing.Timer)evento.getSource()).stop();
                            var raiz = d.getRootPane();
                            Object acao = raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                                    .get(KeyStroke.getKeyStroke("ESCAPE"));
                            raiz.getActionMap().get(acao).actionPerformed(
                                    new ActionEvent(raiz, 0, "ESCAPE"));
                        }
                    }
                });
                fecharAjuda.start();
                try { inicial.getBtnAjuda().doClick(0); } finally { fecharAjuda.stop(); }
                assertEquals(volumeAntes, inicial.getVolume_slide().getValue());
                assertEquals(selecaoAntes, inicial.getCheckBox_beepEmition().isSelected());
                assertTrue(inicial.getCheckBox_localMouse().isSelected());
                inicial.getCheckBox_localMouse().doClick(0);
                var volume = inicial.getVolume_slide();
                var tecla = KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0);
                Object idAcao = volume.getInputMap(JComponent.WHEN_FOCUSED).get(tecla);
                assertNotNull("A seta deve ter uma ação no controle de volume.", idAcao);
                volume.getActionMap().get(idAcao).actionPerformed(
                        new ActionEvent(volume, ActionEvent.ACTION_PERFORMED, idAcao.toString()));
                assertEquals(51, volume.getValue());
                inicial.dispatchEvent(new WindowEvent(inicial, WindowEvent.WINDOW_CLOSING));
                return null;
            });
            aguardar(() -> {
                Configuracao dados = dao.buscarPrimeira();
                return dados != null && dados.getVolumeBeep() == 51 && !dados.isRastreadorAtivo();
            });
            reaberta = abrirJanela();
            mainTela restaurada = reaberta;
            aguardar(() -> noSwing(() -> restaurada.getVolume_slide().isEnabled()));
            noSwing(() -> {
                assertEquals(51, restaurada.getVolume_slide().getValue());
                assertFalse(restaurada.getCheckBox_localMouse().isSelected());
                assertTrue(restaurada.getLabelDescription().getAccessibleContext().getAccessibleName()
                        .startsWith("Assistência pausada."));
                return null;
            });
        } finally {
            fecharJanela(primeira);
            fecharJanela(reaberta);
            Configuracao dados = dao.buscarPrimeira();
            if (dados != null) apagarConfiguracao(dados.getIdConfiguracao());
        }
    }

    @Test
    public void recuperaPreferenciasEAtalhoDaAcaoCorretaEmOutraConexao() throws Exception {
        validarBancoDescartavel();
        var configuracoes = new ConfiguracaoDAO();
        assertNull("A base de teste deve estar vazia.", configuracoes.buscarPrimeira());
        var atalhos = new AtalhoGlobalDAO();
        var inicial = configuracoes.obterOuCriarPadrao();
        assertNotNull(new TipoElementoInterfaceDAO().listarTodos());

        try {
            inicial.setVolumeBeep(37);
            inicial.setRastreadorAtivo(false);
            configuracoes.salvar(inicial);
            atalhos.inserir(new AtalhoGlobal(inicial.getIdConfiguracao(), "outra_acao", "CTRL+ALT", "X"));
            atalhos.salvarAssistencia(inicial.getIdConfiguracao(), "B");
            atalhos.salvarAssistencia(inicial.getIdConfiguracao(), "D");

            var reaberta = new ConfiguracaoDAO().obterOuCriarPadrao();
            assertEquals(37, reaberta.getVolumeBeep());
            assertFalse(reaberta.isRastreadorAtivo());
            assertEquals("D", new AtalhoGlobalDAO().buscarAssistencia(reaberta.getIdConfiguracao()).getTeclaAcao());
            var registros = atalhos.listarPorConfiguracao(reaberta.getIdConfiguracao());
            assertEquals(2, registros.size());
            assertEquals("X", registros.getFirst().getTeclaAcao());
        } finally {
            apagarConfiguracao(inicial.getIdConfiguracao());
        }
    }

    private static void validarBancoDescartavel() throws Exception {
        Assume.assumeTrue("Execute apenas em uma base descartável com schema.sql aplicado.",
                Boolean.getBoolean("teste.postgres"));
        try (var conexao = PostgresConnection.abrir()) {
            assertTrue("Use um banco descartável com nome acessibilidade_teste_*.",
                    conexao.getCatalog().startsWith("acessibilidade_teste_"));
        }
    }

    private static void apagarConfiguracao(int id) throws Exception {
        try (var conexao = PostgresConnection.abrir();
             var comando = conexao.prepareStatement("DELETE FROM configuracao_usuario WHERE id_configuracao = ?")) {
            comando.setInt(1, id);
            comando.executeUpdate();
        }
    }

    private static mainTela abrirJanela() throws Exception {
        return noSwing(() -> {
            mainTela tela = new mainTela();
            var config = new Configuracao();
            config.setEmissaoSonora(false);
            new AcessibilidadeController(tela, config, new Beep(0), new PosicaoMouse(),
                    new ConfiguracaoDAO(), new AtalhoGlobalDAO());
            return tela;
        });
    }

    private static void fecharJanela(mainTela tela) throws Exception {
        if (tela != null) {
            noSwing(() -> {
                if (tela.isDisplayable()) tela.dispatchEvent(new WindowEvent(tela, WindowEvent.WINDOW_CLOSING));
                return null;
            });
        }
    }

    private static <T> T noSwing(Callable<T> acao) throws Exception {
        var tarefa = new FutureTask<>(acao);
        SwingUtilities.invokeLater(tarefa);
        return tarefa.get(5, TimeUnit.SECONDS);
    }

    private static void aguardar(Callable<Boolean> condicao) throws Exception {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        do {
            if (condicao.call()) return;
            Thread.sleep(50);
        } while (System.nanoTime() < limite);
        fail("A janela ou a gravação das preferências não ficou pronta a tempo.");
    }
}
