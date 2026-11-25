package com.mycompany.digital_acess_project.controller;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;
import com.mycompany.digital_acess_project.dao.AtalhoGlobalDAO;
import com.mycompany.digital_acess_project.dao.ConfiguracaoDAO;
import com.mycompany.digital_acess_project.dao.TipoElementoInterfaceDAO;
import com.mycompany.digital_acess_project.model.AtalhoGlobal;
import com.mycompany.digital_acess_project.model.Beep;
import com.mycompany.digital_acess_project.model.Configuracao;
import com.mycompany.digital_acess_project.model.PosicaoMouse;
import com.mycompany.digital_acess_project.model.TipoElementoInterface;
import com.mycompany.digital_acess_project.view.mainTela;

import java.awt.Color;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class AcessibilidadeController implements NativeKeyListener {

    private final mainTela view;
    private Configuracao config;
    private final Beep beepModel;
    private final PosicaoMouse mouseModel;

    private final ConfiguracaoDAO configuracaoDAO;
    private final AtalhoGlobalDAO atalhoGlobalDAO;
    private final TipoElementoInterfaceDAO tipoElementoDAO;

    private List<AtalhoGlobal> atalhosCarregados;
    private List<TipoElementoInterface> tiposElementosCarregados;
    private boolean bancoDisponivel;

    private boolean ctrlPressionado = false;
    private boolean altPressionado = false;
    private int codigoTeclaAcao = NativeKeyEvent.VC_A; // Padrao: Ctrl + Alt + A

    private ScheduledExecutorService executorMonitoramento;
    private final int larguraTela;
    private final int alturaTela;

    public AcessibilidadeController(mainTela view, Configuracao config,
                                    Beep beepModel, PosicaoMouse mouseModel,
                                    ConfiguracaoDAO configuracaoDAO,
                                    AtalhoGlobalDAO atalhoGlobalDAO,
                                    TipoElementoInterfaceDAO tipoElementoDAO) {
        this.view = view;
        this.config = config;
        this.beepModel = beepModel;
        this.mouseModel = mouseModel;
        this.configuracaoDAO = configuracaoDAO;
        this.atalhoGlobalDAO = atalhoGlobalDAO;
        this.tipoElementoDAO = tipoElementoDAO;
        this.larguraTela = Toolkit.getDefaultToolkit().getScreenSize().width;
        this.alturaTela = Toolkit.getDefaultToolkit().getScreenSize().height;
        this.atalhosCarregados = new ArrayList<>();
        this.tiposElementosCarregados = new ArrayList<>();

        carregarDadosPersistidos();
        sincronizarViewComModel();
        inicializarEventos();
        registrarAtalhoGlobal();
    }

    public AcessibilidadeController(mainTela view, Configuracao config,
                                    Beep beepModel, PosicaoMouse mouseModel,
                                    ConfiguracaoDAO configuracaoDAO) {
        this(view, config, beepModel, mouseModel, configuracaoDAO,
                new AtalhoGlobalDAO(), new TipoElementoInterfaceDAO());
    }

    private void carregarDadosPersistidos() {
        try {
            Configuracao configBanco = configuracaoDAO.obterOuCriarPadrao();
            if (configBanco != null) {
                this.config = configBanco;
            }
            this.atalhosCarregados = atalhoGlobalDAO.listarPorConfiguracao(this.config.getIdConfiguracao());
            this.tiposElementosCarregados = tipoElementoDAO.listarTodos();
            this.bancoDisponivel = true;

            if (!atalhosCarregados.isEmpty()) {
                aplicarTeclaAtalhoSalva(atalhosCarregados.get(0).getTeclaAcao());
            }
        } catch (SQLException | IllegalStateException e) {
            this.bancoDisponivel = false;
            System.err.println("[Aviso] Banco de dados indisponivel (" + e.getMessage()
                    + "). Operando com configuracoes locais em memoria.");
        }
    }

    private void sincronizarViewComModel() {
        view.getCheckBox_beepEmition().setSelected(config.isEmissaoSonora());
        view.getCheckBox_localMouse().setSelected(config.isRastreadorAtivo());
        view.getVolume_slide().setValue(config.getVolumeBeep());
        view.getSlider_volumeVoz().setValue(config.getVolumeVoz());

        // Ajusta ComboBox de narrador para refletir integracao externa (NVDA/JAWS/Orca)
        view.getVozes_button().setModel(new DefaultComboBoxModel<>(new String[]{
            "Leitor Externo (NVDA / JAWS / Orca)"
        }));
        view.getVozes_button().setEnabled(false);

        // Preenche painel de descricao com orientacao clara e alto contraste
        view.getLabelDescription().setForeground(Color.WHITE);
        atualizarTextoDescricao();

        beepModel.setVolume(config.getVolumeBeep());
        avaliarEstadoMonitoramento();
    }

    private void atualizarTextoDescricao() {
        String letraAtalho = NativeKeyEvent.getKeyText(codigoTeclaAcao);
        String status = (config.isEmissaoSonora() && config.isRastreadorAtivo()) ? "ATIVO" : "PAUSADO";
        view.getLabelDescription().setText("<html><body style='width: 140px; padding: 4px;'>"
                + "<b>Status:</b> " + status + "<br><br>"
                + "<b>Atalho Global:</b><br>Ctrl + Alt + " + letraAtalho + "<br><br>"
                + "<b>Eixo Y:</b> 400Hz - 1200Hz<br>"
                + "<b>Eixo X:</b> Estereo Esq/Dir"
                + "</body></html>");
    }

    private void inicializarEventos() {
        view.getCheckBox_beepEmition().addActionListener(e -> {
            config.setEmissaoSonora(view.getCheckBox_beepEmition().isSelected());
            atualizarTextoDescricao();
            avaliarEstadoMonitoramento();
        });

        view.getCheckBox_localMouse().addActionListener(e -> {
            config.setRastreadorAtivo(view.getCheckBox_localMouse().isSelected());
            atualizarTextoDescricao();
            salvarConfiguracao();
            avaliarEstadoMonitoramento();
        });

        view.getVolume_slide().addChangeListener(e -> {
            int novoVolume = view.getVolume_slide().getValue();
            config.setVolumeBeep(novoVolume);
            beepModel.setVolume(novoVolume);
            if (!view.getVolume_slide().getValueIsAdjusting()) {
                salvarConfiguracao();
            }
        });

        view.getSlider_volumeVoz().addChangeListener(e -> {
            config.setVolumeVoz(view.getSlider_volumeVoz().getValue());
            if (!view.getSlider_volumeVoz().getValueIsAdjusting()) {
                salvarConfiguracao();
            }
        });

        // Botao Configuracoes: permite alterar a tecla de acao do atalho global (Ctrl + Alt + [Tecla])
        view.getBtnConfiguracoes().addActionListener(e -> abrirDialogoConfiguracaoAtalho());

        view.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                pararMonitoramentoSonoro();
                try {
                    GlobalScreen.unregisterNativeHook();
                } catch (NativeHookException ex) {
                    System.err.println("Erro ao liberar hook global: " + ex.getMessage());
                }
            }
        });
    }

    private void abrirDialogoConfiguracaoAtalho() {
        String letraAtual = NativeKeyEvent.getKeyText(codigoTeclaAcao);
        String novaLetra = JOptionPane.showInputDialog(
                view,
                "Atalho Global atual: Ctrl + Alt + " + letraAtual
                + "\nDigite uma unica letra (A-Z) para alterar a tecla de acao:",
                "Configuracoes de Atalho Global",
                JOptionPane.QUESTION_MESSAGE
        );

        if (novaLetra != null && !novaLetra.trim().isEmpty()) {
            char c = Character.toUpperCase(novaLetra.trim().charAt(0));
            if (c >= 'A' && c <= 'Z') {
                aplicarTeclaAtalhoSalva(String.valueOf(c));
                atualizarTextoDescricao();
                persistirAtalhoGlobal(String.valueOf(c));
            } else {
                JOptionPane.showMessageDialog(view, "Informe apenas uma letra de A a Z.", "Atalho Invalido", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void aplicarTeclaAtalhoSalva(String letra) {
        if (letra == null || letra.isBlank()) return;
        char c = Character.toUpperCase(letra.trim().charAt(0));
        switch (c) {
            case 'A' -> codigoTeclaAcao = NativeKeyEvent.VC_A;
            case 'B' -> codigoTeclaAcao = NativeKeyEvent.VC_B;
            case 'C' -> codigoTeclaAcao = NativeKeyEvent.VC_C;
            case 'D' -> codigoTeclaAcao = NativeKeyEvent.VC_D;
            case 'E' -> codigoTeclaAcao = NativeKeyEvent.VC_E;
            case 'F' -> codigoTeclaAcao = NativeKeyEvent.VC_F;
            case 'G' -> codigoTeclaAcao = NativeKeyEvent.VC_G;
            case 'H' -> codigoTeclaAcao = NativeKeyEvent.VC_H;
            case 'I' -> codigoTeclaAcao = NativeKeyEvent.VC_I;
            case 'J' -> codigoTeclaAcao = NativeKeyEvent.VC_J;
            case 'K' -> codigoTeclaAcao = NativeKeyEvent.VC_K;
            case 'L' -> codigoTeclaAcao = NativeKeyEvent.VC_L;
            case 'M' -> codigoTeclaAcao = NativeKeyEvent.VC_M;
            case 'N' -> codigoTeclaAcao = NativeKeyEvent.VC_N;
            case 'O' -> codigoTeclaAcao = NativeKeyEvent.VC_O;
            case 'P' -> codigoTeclaAcao = NativeKeyEvent.VC_P;
            case 'Q' -> codigoTeclaAcao = NativeKeyEvent.VC_Q;
            case 'R' -> codigoTeclaAcao = NativeKeyEvent.VC_R;
            case 'S' -> codigoTeclaAcao = NativeKeyEvent.VC_S;
            case 'T' -> codigoTeclaAcao = NativeKeyEvent.VC_T;
            case 'U' -> codigoTeclaAcao = NativeKeyEvent.VC_U;
            case 'V' -> codigoTeclaAcao = NativeKeyEvent.VC_V;
            case 'W' -> codigoTeclaAcao = NativeKeyEvent.VC_W;
            case 'X' -> codigoTeclaAcao = NativeKeyEvent.VC_X;
            case 'Y' -> codigoTeclaAcao = NativeKeyEvent.VC_Y;
            case 'Z' -> codigoTeclaAcao = NativeKeyEvent.VC_Z;
            default -> codigoTeclaAcao = NativeKeyEvent.VC_A;
        }
    }

    private void persistirAtalhoGlobal(String letra) {
        if (!bancoDisponivel || config.getIdConfiguracao() == 0) return;
        try {
            if (atalhosCarregados.isEmpty()) {
                AtalhoGlobal novo = new AtalhoGlobal(config.getIdConfiguracao(), "alternar_assistencia", "CTRL+ALT", letra);
                atalhoGlobalDAO.inserir(novo);
                atalhosCarregados.add(novo);
            } else {
                AtalhoGlobal existente = atalhosCarregados.get(0);
                existente.setTeclaAcao(letra);
                atalhoGlobalDAO.atualizar(existente);
            }
        } catch (SQLException e) {
            System.err.println("[Erro] Falha ao salvar atalho global: " + e.getMessage());
        }
    }

    private void registrarAtalhoGlobal() {
        try {
            Logger loggerHook = Logger.getLogger(GlobalScreen.class.getPackage().getName());
            loggerHook.setLevel(Level.OFF);
            loggerHook.setUseParentHandlers(false);

            GlobalScreen.registerNativeHook();
            GlobalScreen.addNativeKeyListener(this);
        } catch (NativeHookException e) {
            System.err.println("[Aviso] Nao foi possivel registrar atalho global: " + e.getMessage());
        }
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        int code = e.getKeyCode();
        if (code == NativeKeyEvent.VC_CONTROL) {
            ctrlPressionado = true;
        } else if (code == NativeKeyEvent.VC_ALT) {
            altPressionado = true;
        } else if (ctrlPressionado && altPressionado && code == codigoTeclaAcao) {
            SwingUtilities.invokeLater(this::alternarEstadoAssistencia);
        }
    }

    @Override
    public void nativeKeyReleased(NativeKeyEvent e) {
        int code = e.getKeyCode();
        if (code == NativeKeyEvent.VC_CONTROL) {
            ctrlPressionado = false;
        } else if (code == NativeKeyEvent.VC_ALT) {
            altPressionado = false;
        }
    }

    @Override
    public void nativeKeyTyped(NativeKeyEvent e) {
        // Nao utilizado
    }

    private void salvarConfiguracao() {
        if (!bancoDisponivel) {
            return;
        }
        try {
            configuracaoDAO.salvar(config);
        } catch (SQLException | IllegalStateException e) {
            System.err.println("[Erro] Falha ao persistir configuracao no banco: " + e.getMessage());
        }
    }

    /** Alterna assistencia via atalho global e emite tom agudo (1000Hz) ao ativar ou grave (450Hz) ao desativar (UC-1). */
    public void alternarEstadoAssistencia() {
        boolean novoEstado = !config.isEmissaoSonora();
        config.setEmissaoSonora(novoEstado);
        view.getCheckBox_beepEmition().setSelected(novoEstado);
        atualizarTextoDescricao();
        avaliarEstadoMonitoramento();

        if (novoEstado) {
            beepModel.emitirConfirmacao(1000, 140); // Tom agudo: ativado
        } else {
            beepModel.emitirConfirmacao(450, 140);  // Tom grave: desativado
        }
    }

    private void avaliarEstadoMonitoramento() {
        if (config.isEmissaoSonora() && config.isRastreadorAtivo()) {
            iniciarMonitoramentoSonoro();
        } else {
            pararMonitoramentoSonoro();
        }
    }

    private synchronized void iniciarMonitoramentoSonoro() {
        if (executorMonitoramento != null && !executorMonitoramento.isShutdown()) {
            return;
        }

        executorMonitoramento = Executors.newSingleThreadScheduledExecutor();
        executorMonitoramento.scheduleAtFixedRate(() -> {
            mouseModel.atualizar();
            beepModel.atualizarFrequencia(mouseModel, larguraTela, alturaTela);
            beepModel.emitir();
        }, 0, 50, TimeUnit.MILLISECONDS);
    }

    private synchronized void pararMonitoramentoSonoro() {
        if (executorMonitoramento != null && !executorMonitoramento.isShutdown()) {
            executorMonitoramento.shutdownNow();
        }
        beepModel.parar();
    }

    public List<AtalhoGlobal> getAtalhosCarregados() {
        return atalhosCarregados;
    }

    public List<TipoElementoInterface> getTiposElementosCarregados() {
        return tiposElementosCarregados;
    }
}