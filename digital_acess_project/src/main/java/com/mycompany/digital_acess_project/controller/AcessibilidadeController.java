package com.mycompany.digital_acess_project.controller;

import com.mycompany.digital_acess_project.dao.AtalhoGlobalDAO;
import com.mycompany.digital_acess_project.dao.ConfiguracaoDAO;
import com.mycompany.digital_acess_project.model.AtalhoGlobal;
import com.mycompany.digital_acess_project.model.Beep;
import com.mycompany.digital_acess_project.model.Configuracao;
import com.mycompany.digital_acess_project.model.PosicaoMouse;
import com.mycompany.digital_acess_project.platform.AtalhoSistema;
import com.mycompany.digital_acess_project.view.mainTela;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class AcessibilidadeController {
    private final mainTela view;
    private final ConfiguracaoDAO configuracaoDAO;
    private final AtalhoGlobalDAO atalhoDAO;
    private final MonitoramentoSonoro monitoramento;
    private final AtalhoSistema atalho = new AtalhoSistema(this::alternarEstadoAssistencia);
    private final java.util.concurrent.ExecutorService banco = Executors.newSingleThreadExecutor();
    private final java.util.concurrent.ExecutorService registro = Executors.newSingleThreadExecutor();
    private final Timer salvarVolume = new Timer(250, e -> salvarConfiguracao());
    private Configuracao config;
    private String letra = "A";
    private boolean atalhoRegistrado;
    private boolean bancoDisponivel;
    private boolean configuracaoCarregada;
    private boolean erroConfiguracao;
    private boolean erroAtalho;
    private boolean fechando;
    private boolean ajudaAberta;

    public AcessibilidadeController(mainTela view, Configuracao config,
                                    Beep beep, PosicaoMouse mouse, ConfiguracaoDAO configuracaoDAO,
                                    AtalhoGlobalDAO atalhoDAO) {
        this.view = view;
        this.config = config;
        this.configuracaoDAO = configuracaoDAO;
        this.atalhoDAO = atalhoDAO;
        monitoramento = new MonitoramentoSonoro(view, mouse, beep);

        salvarVolume.setRepeats(false);
        view.getCheckBox_beepEmition().setSelected(config.isEmissaoSonora());
        prepararAjustes(false);
        sincronizar();
        conectarControles();
        banco.execute(this::carregarConfiguracao);
    }

    private void carregarConfiguracao() {
        Configuracao salva = null;
        String letraSalva = "A";
        try {
            salva = configuracaoDAO.obterOuCriarPadrao();
            AtalhoGlobal registroSalvo = atalhoDAO.buscarAssistencia(salva.getIdConfiguracao());
            if (registroSalvo != null) {
                try {
                    letraSalva = AtalhoGlobal.normalizarLetra(registroSalvo.getTeclaAcao());
                } catch (IllegalArgumentException e) {
                    System.err.println("A tecla salva é inválida. Usando o atalho padrão.");
                }
            }
        } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
            System.err.println("Preferências indisponíveis: " + e.getMessage());
            salva = null;
        }
        Configuracao inicial = salva;
        String teclaInicial = letraSalva;
        SwingUtilities.invokeLater(() -> concluirCarga(inicial, teclaInicial));
    }

    private void concluirCarga(Configuracao inicial, String teclaInicial) {
        if (fechando) return;
        if (inicial != null) {
            inicial.setEmissaoSonora(config.isEmissaoSonora());
            config = inicial;
            bancoDisponivel = true;
        }
        configuracaoCarregada = true;
        letra = teclaInicial;
        sincronizar();
        prepararAjustes(true);
        view.getBtnConfiguracoes().setEnabled(false);
        registrarAtalho(teclaInicial, false);
    }

    private void prepararAjustes(boolean pronto) {
        view.getCheckBox_localMouse().setEnabled(pronto);
        view.getVolume_slide().setEnabled(pronto);
        view.getBtnConfiguracoes().setEnabled(pronto);
    }

    private void conectarControles() {
        view.getCheckBox_beepEmition().addActionListener(e -> {
            config.setEmissaoSonora(view.getCheckBox_beepEmition().isSelected());
            sincronizar();
        });
        view.getCheckBox_localMouse().addActionListener(e -> {
            config.setRastreadorAtivo(view.getCheckBox_localMouse().isSelected());
            sincronizar();
            salvarConfiguracao();
        });
        view.getVolume_slide().addChangeListener(e -> {
            if (!view.getVolume_slide().isEnabled()) return;
            config.setVolumeBeep(view.getVolume_slide().getValue());
            monitoramento.atualizar(configuracaoCarregada && !ajudaAberta && config.isOrientacaoAtiva(),
                configuracaoCarregada && !ajudaAberta && config.isIdentificacaoAtiva(), config.getVolumeBeep());
            view.atualizarVolume();
            if (!view.getVolume_slide().getValueIsAdjusting()) salvarVolume.restart();
        });
        view.getBtnAjuda().addActionListener(e -> mostrarAjuda());
        view.getBtnConfiguracoes().addActionListener(e -> configurarAtalho());
        view.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                fechar();
            }
        });
    }

    private void mostrarAjuda() {
        if (ajudaAberta || fechando) return;
        java.awt.Component foco = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        ajudaAberta = true;
        sincronizar();
        try {
            com.mycompany.digital_acess_project.view.Instrucoes.mostrar(view, letra, monitoramento::demonstrar);
        } finally {
            monitoramento.cancelarExemplo();
            ajudaAberta = false;
            sincronizar();
            if (foco != null && foco.isShowing() && foco.isEnabled()) foco.requestFocusInWindow();
            else view.getBtnAjuda().requestFocusInWindow();
        }
    }

    private void configurarAtalho() {
        String entrada = JOptionPane.showInputDialog(view,
                "Escolha uma letra de A a Z para usar com Ctrl + Alt.\n"
                        + "Para ajustar a voz, use as configurações do seu leitor de tela.",
                letra);
        if (entrada == null) {
            view.getBtnConfiguracoes().requestFocusInWindow();
            return;
        }
        try {
            String nova = AtalhoGlobal.normalizarLetra(entrada);
            view.getBtnConfiguracoes().setEnabled(false);
            registrarAtalho(nova, true);
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(view, e.getMessage(), "Atalho inválido",
                    JOptionPane.WARNING_MESSAGE);
            view.getBtnConfiguracoes().requestFocusInWindow();
        }
    }

    private void registrarAtalho(String nova, boolean escolhaUsuario) {
        registro.execute(() -> {
            AtalhoSistema.Resultado resultado = atalho.registrar(nova);
            SwingUtilities.invokeLater(() -> {
                if (fechando) return;
                if (resultado == AtalhoSistema.Resultado.OK) {
                    letra = nova;
                    atalhoRegistrado = true;
                    if (escolhaUsuario) salvarAtalho(nova);
                } else {
                    if (resultado == AtalhoSistema.Resultado.INDISPONIVEL) atalhoRegistrado = false;
                    monitoramento.confirmar(320);
                }
                sincronizar();
                view.getBtnConfiguracoes().setEnabled(true);
                if (escolhaUsuario && resultado != AtalhoSistema.Resultado.OK) {
                    String aviso = resultado == AtalhoSistema.Resultado.OCUPADO
                            ? "Essa combinação já está em uso. Escolha outra letra."
                            : "O atalho global está indisponível. Use os controles da janela.";
                    JOptionPane.showMessageDialog(view, aviso, "Atalho global", JOptionPane.WARNING_MESSAGE);
                }
                if (escolhaUsuario) view.getBtnConfiguracoes().requestFocusInWindow();
            });
        });
    }

    public void alternarEstadoAssistencia() {
        if (fechando) return;
        boolean rastreadorEstavaAtivo = config.isRastreadorAtivo();
        boolean ativo = config.alternarAssistencia();
        sincronizar();
        monitoramento.confirmar(ativo ? 1000 : 450);
        if (!rastreadorEstavaAtivo && ativo) salvarConfiguracao();
    }

    private void sincronizar() {
        view.getCheckBox_localMouse().setSelected(config.isRastreadorAtivo());
        view.getCheckBox_beepEmition().setSelected(config.isEmissaoSonora());
        if (view.getVolume_slide().getValue() != config.getVolumeBeep()) {
            view.getVolume_slide().setValue(config.getVolumeBeep());
        }
        view.atualizarVolume();
        monitoramento.atualizar(configuracaoCarregada && !ajudaAberta && config.isOrientacaoAtiva(),
                configuracaoCarregada && !ajudaAberta && config.isIdentificacaoAtiva(), config.getVolumeBeep());

        String status = !config.isAssistenciaAtiva() ? "Assistência pausada"
                : config.isOrientacaoAtiva() && config.isIdentificacaoAtiva() ? "Orientação e identificação ativas"
                : config.isOrientacaoAtiva() ? "Somente orientação ativa" : "Somente identificação ativa";
        String detalhes = atalhoRegistrado ? "Ctrl + Alt + " + letra : "Atalho global indisponível";
        if (!configuracaoCarregada) {
            status = "Iniciando assistência";
            detalhes = "Carregando preferências";
        } else if (!bancoDisponivel || erroConfiguracao || erroAtalho) {
            detalhes += "<br>As alterações valem até fechar o programa.";
        }
        if (com.mycompany.digital_acess_project.platform.AuxiliarLinux.disponivelNoSistema()
                && com.mycompany.digital_acess_project.platform.AuxiliarLinux.sessaoWayland()) {
            detalhes += "<br>Linux/WSLg: assistência global indisponível nesta sessão. Use Linux X11 ou a versão Windows.";
        }
        view.anunciarEstado(status, detalhes);
    }

    private void salvarConfiguracao() {
        if (!bancoDisponivel) return;
        Configuracao copia = config.copiar();
        banco.execute(() -> {
            try {
                configuracaoDAO.salvar(copia);
                SwingUtilities.invokeLater(() -> atualizarStatusGravacao(false, false));
            } catch (SQLException | IllegalStateException e) {
                informarErroAoSalvar(e, false);
            }
        });
    }

    private void salvarAtalho(String novaLetra) {
        if (!bancoDisponivel) return;
        int id = config.getIdConfiguracao();
        banco.execute(() -> {
            try {
                atalhoDAO.salvarAssistencia(id, novaLetra);
                SwingUtilities.invokeLater(() -> atualizarStatusGravacao(true, false));
            } catch (SQLException | IllegalStateException e) {
                informarErroAoSalvar(e, true);
            }
        });
    }

    private void informarErroAoSalvar(Exception erro, boolean doAtalho) {
        System.err.println("Não foi possível salvar as preferências: " + erro.getMessage());
        SwingUtilities.invokeLater(() -> atualizarStatusGravacao(doAtalho, true));
    }

    private void atualizarStatusGravacao(boolean doAtalho, boolean falhou) {
        if (fechando || (doAtalho ? erroAtalho : erroConfiguracao) == falhou) return;
        if (doAtalho) erroAtalho = falhou;
        else erroConfiguracao = falhou;
        sincronizar();
    }

    private void fechar() {
        if (fechando) return;
        fechando = true;
        if (salvarVolume.isRunning()) {
            salvarVolume.stop();
            salvarConfiguracao();
        }
        view.dispose();
        monitoramento.close();
        registro.execute(atalho::close);
        registro.shutdown();
        banco.shutdown();
    }
}
