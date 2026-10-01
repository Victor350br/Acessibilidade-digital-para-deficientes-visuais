package main.java.controller;

import UI.mainTela;
import main.java.model.Beep;
import main.java.model.Configuracao;
import main.java.model.PosicaoMouse;
import java.awt.Toolkit;

public class AcessibilidadeController {
    private mainTela view;
    private Configuracao config;
    private Beep beepModel;
    private PosicaoMouse mouseModel;
    
    private Thread monitorThread;
    // 'volatile' garante leitura/escrita segura da variável entre a thread principal e a thread de monitoramento
    private volatile boolean executandoMonitoramento = false; 

    public AcessibilidadeController(mainTela view, Configuracao config, Beep beepModel, PosicaoMouse mouseModel) {
        this.view = view;
        this.config = config;
        this.beepModel = beepModel;
        this.mouseModel = mouseModel;
        
        inicializarEventos();
        sincronizarViewComModel();
    }

    private void inicializarEventos() {
        view.getCheckBox_beepEmition().addActionListener(e -> {
            boolean ativo = view.getCheckBox_beepEmition().isSelected();
            config.setEmissaoSonora(ativo);
            
            if (ativo && config.isLocalizacaoMouse()) {
                iniciarMonitoramentoSonoro();
            } else {
                pararMonitoramentoSonoro();
            }
        });

        view.getCheckBox_localMouse().addActionListener(e -> {
            boolean ativo = view.getCheckBox_localMouse().isSelected();
            config.setLocalizacaoMouse(ativo);
            
            if (ativo && config.isEmissaoSonora()) {
                iniciarMonitoramentoSonoro();
            } else {
                pararMonitoramentoSonoro();
            }
        });

        view.getVolume_slide().addChangeListener(e -> {
            double novoVolume = view.getVolume_slide().getValue();
            config.setVolumeBeep(novoVolume);
            beepModel.setVolume(novoVolume);
        });
    }

    private void sincronizarViewComModel() {
        view.getCheckBox_beepEmition().setSelected(config.isEmissaoSonora());
        view.getCheckBox_localMouse().setSelected(config.isLocalizacaoMouse());
        view.getVolume_slide().setValue((int) config.getVolumeBeep());
        
        if (config.isEmissaoSonora() && config.isLocalizacaoMouse()) {
            iniciarMonitoramentoSonoro();
        }
    }

    public void iniciarMonitoramentoSonoro() {
        if (executandoMonitoramento) return;
        
        executandoMonitoramento = true;
        int alturaTela = Toolkit.getDefaultToolkit().getScreenSize().height;

        monitorThread = new Thread(() -> {
            while (executandoMonitoramento) {
                if (config.isLocalizacaoMouse() && config.isEmissaoSonora()) {
                    mouseModel.atualizar();
                    beepModel.atualizarFrequencia(mouseModel, alturaTela);
                    beepModel.emitir();
                }
                
                try {
                    Thread.sleep(50);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        
        monitorThread.setDaemon(true); 
        monitorThread.start();
    }

    public void pararMonitoramentoSonoro() {
        executandoMonitoramento = false;
        if (monitorThread != null) {
            monitorThread.interrupt();
        }
    }
}