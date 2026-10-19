package main.java.controller;

import UI.mainTela;
import main.java.model.Beep;
import main.java.model.Configuracao;
import main.java.model.PosicaoMouse;
import java.awt.Toolkit;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AcessibilidadeController {
    private mainTela view;
    private Configuracao config;
    private Beep beepModel;
    private PosicaoMouse mouseModel;
    
   
    private ScheduledExecutorService executorMonitoramento;
    private final int alturaTela;

    public AcessibilidadeController(mainTela view, Configuracao config, Beep beepModel, PosicaoMouse mouseModel) {
        this.view = view;
        this.config = config;
        this.beepModel = beepModel;
        this.mouseModel = mouseModel;
        this.alturaTela = Toolkit.getDefaultToolkit().getScreenSize().height;
        
        sincronizarViewComModel();
        inicializarEventos();
    }

    private void sincronizarViewComModel() {
        // inicializa a view com os valores padrão definidos no Model
        view.getCheckBox_beepEmition().setSelected(config.isEmissaoSonora());
        view.getCheckBox_localMouse().setSelected(config.isLocalizacaoMouse());
        view.getVolume_slide().setValue((int) config.getVolumeBeep());
        view.getSlider_volumeVoz().setValue((int) config.getVolumeVoz()); // NOVO
        view.getComboBox_vozes().setSelectedIndex(config.getNarrador() - 1); // NOVO
        
        avaliarEstadoMonitoramento();
    }

    private void inicializarEventos() {
        view.getCheckBox_beepEmition().addActionListener(e -> {
            config.setEmissaoSonora(view.getCheckBox_beepEmition().isSelected());
            avaliarEstadoMonitoramento();
        });

        view.getCheckBox_localMouse().addActionListener(e -> {
            config.setLocalizacaoMouse(view.getCheckBox_localMouse().isSelected());
            avaliarEstadoMonitoramento();
        });

        view.getVolume_slide().addChangeListener(e -> {
            double novoVolume = view.getVolume_slide().getValue();
            config.setVolumeBeep(novoVolume);
            beepModel.setVolume(novoVolume);
        });

        // NOVOS LISTENERS
        view.getSlider_volumeVoz().addChangeListener(e -> {
            config.setVolumeVoz(view.getSlider_volumeVoz().getValue());
        });

        view.getComboBox_vozes().addActionListener(e -> {
            config.setNarrador(view.getComboBox_vozes().getSelectedIndex() + 1);
        });
    }

    private void avaliarEstadoMonitoramento() {
        if (config.isEmissaoSonora() && config.isLocalizacaoMouse()) {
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
    }
}