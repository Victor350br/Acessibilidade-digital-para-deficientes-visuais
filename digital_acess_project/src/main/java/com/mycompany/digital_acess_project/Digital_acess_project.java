package com.mycompany.digital_acess_project;

import com.mycompany.digital_acess_project.controller.AcessibilidadeController;
import com.mycompany.digital_acess_project.dao.AtalhoGlobalDAO;
import com.mycompany.digital_acess_project.dao.ConfiguracaoDAO;
import com.mycompany.digital_acess_project.model.Beep;
import com.mycompany.digital_acess_project.model.Configuracao;
import com.mycompany.digital_acess_project.model.PosicaoMouse;
import com.mycompany.digital_acess_project.view.mainTela;

import javax.swing.SwingUtilities;

public class Digital_acess_project {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Configuracao config = new Configuracao();
            PosicaoMouse mouseModel = new PosicaoMouse();
            Beep beepModel = new Beep(config.getVolumeBeep());

            ConfiguracaoDAO configuracaoDAO = new ConfiguracaoDAO();
            AtalhoGlobalDAO atalhoGlobalDAO = new AtalhoGlobalDAO();

            mainTela tela = new mainTela();
            new AcessibilidadeController(
                    tela,
                    config,
                    beepModel,
                    mouseModel,
                    configuracaoDAO,
                    atalhoGlobalDAO
            );

            tela.setVisible(true);
        });
    }
}