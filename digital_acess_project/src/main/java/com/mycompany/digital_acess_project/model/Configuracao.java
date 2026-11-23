package com.mycompany.digital_acess_project.model;

/**
 * Preferencias do usuario. Os volumes persistidos correspondem a
 * configuracao_usuario; emissaoSonora e mantida apenas em memoria.
 */
public class Configuracao {

    private int idConfiguracao;
    private int volumeBeep;
    private int volumeVoz;
    private boolean rastreadorAtivo;
    private boolean emissaoSonora;

    public Configuracao() {
        this(50, 50, true, true);
    }

    public Configuracao(int volumeBeep, int volumeVoz,
                        boolean rastreadorAtivo, boolean emissaoSonora) {
        setVolumeBeep(volumeBeep);
        setVolumeVoz(volumeVoz);
        this.rastreadorAtivo = rastreadorAtivo;
        this.emissaoSonora = emissaoSonora;
    }

    public int getIdConfiguracao() {
        return idConfiguracao;
    }

    public void setIdConfiguracao(int idConfiguracao) {
        this.idConfiguracao = idConfiguracao;
    }

    public int getVolumeBeep() {
        return volumeBeep;
    }

    public void setVolumeBeep(int volumeBeep) {
        validarVolume(volumeBeep, "volumeBeep");
        this.volumeBeep = volumeBeep;
    }

    public int getVolumeVoz() {
        return volumeVoz;
    }

    public void setVolumeVoz(int volumeVoz) {
        validarVolume(volumeVoz, "volumeVoz");
        this.volumeVoz = volumeVoz;
    }

    public boolean isRastreadorAtivo() {
        return rastreadorAtivo;
    }

    public void setRastreadorAtivo(boolean rastreadorAtivo) {
        this.rastreadorAtivo = rastreadorAtivo;
    }

    /** Estado de execucao da aplicacao; nao e persistido no schema atual. */
    public boolean isEmissaoSonora() {
        return emissaoSonora;
    }

    public void setEmissaoSonora(boolean emissaoSonora) {
        this.emissaoSonora = emissaoSonora;
    }

    private static void validarVolume(int volume, String campo) {
        if (volume < 0 || volume > 100) {
            throw new IllegalArgumentException(campo + " deve estar entre 0 e 100.");
        }
    }
}
