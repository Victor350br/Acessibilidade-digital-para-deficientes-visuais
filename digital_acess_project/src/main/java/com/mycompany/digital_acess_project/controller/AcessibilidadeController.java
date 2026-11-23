package com.mycompany.digital_acess_project.controller;

import UI.mainTela;
import com.mycompany.digital_acess_project.dao.ConfiguracaoDAO;
import com.mycompany.digital_acess_project.model.Beep;
import com.mycompany.digital_acess_project.model.Configuracao;
import com.mycompany.digital_acess_project.model.PosicaoMouse;
import java.awt.Toolkit;
import java.sql.SQLException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AcessibilidadeController {
    private mainTela view;
    private Configuracao config;
    private Beep beepModel;
    private PosicaoMouse mouseModel;
    private final ConfiguracaoDAO configuracaoDAO;
    
   
    private ScheduledExecutorService executorMonitoramento;
    private final int alturaTela;

    public AcessibilidadeController(mainTela view, Configuracao config,
                                    Beep beepModel, PosicaoMouse mouseModel,
                                    ConfiguracaoDAO configuracaoDAO) {
        this.view = view;
        this.config = config;
        this.beepModel = beepModel;
        this.mouseModel = mouseModel;
        this.configuracaoDAO = configuracaoDAO;
        this.alturaTela = Toolkit.getDefaultToolkit().getScreenSize().height;
        
        sincronizarViewComModel();
        inicializarEventos();
    }

    private void sincronizarViewComModel() {
        // inicializa a view com os valores padrão definidos no Model
        view.getCheckBox_beepEmition().setSelected(config.isEmissaoSonora());
        view.getCheckBox_localMouse().setSelected(config.isRastreadorAtivo());
        view.getVolume_slide().setValue(config.getVolumeBeep());
        view.getSlider_volumeVoz().setValue(config.getVolumeVoz());
        avaliarEstadoMonitoramento();
    }

    private void inicializarEventos() {
        view.getCheckBox_beepEmition().addActionListener(e -> {
            config.setEmissaoSonora(view.getCheckBox_beepEmition().isSelected());
            avaliarEstadoMonitoramento();
        });

        view.getCheckBox_localMouse().addActionListener(e -> {
            config.setRastreadorAtivo(view.getCheckBox_localMouse().isSelected());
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
    }

    private void salvarConfiguracao() {
        try {
            configuracaoDAO.salvar(config);
        } catch (SQLException e) {
            javax.swing.JOptionPane.showMessageDialog(
                    view,
                    "Nao foi possivel salvar a configuracao no banco. SQLState: "
                            + e.getSQLState(),
                    "Erro ao salvar configuracao",
                    javax.swing.JOptionPane.ERROR_MESSAGE
            );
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
            beepModel.atualizarFrequencia(mouseModel, alturaTela);
            beepModel.emitir();
        }, 0, 50, TimeUnit.MILLISECONDS); 
         
    }

    private synchronized void pararMonitoramentoSonoro() {
        if (executorMonitoramento != null && !executorMonitoramento.isShutdown()) {
            executorMonitoramento.shutdownNow();
        }
        beepModel.parar();
    }
}
