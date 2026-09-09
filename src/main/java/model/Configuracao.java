package main.java.model;

public class Configuracao {

    private double volumeBeep;
    private double volumeVoz;
    private boolean localizacaoMouse;
    private boolean emissaoSonora;
    private int narrador;

    public Configuracao() {

        this.volumeBeep = 50.0;
        this.volumeVoz = 50.0;
        this.localizacaoMouse = true;
        this.emissaoSonora = true;
        this.narrador = 1;
    }

    public double getVolumeBeep() {
        return volumeBeep;
    }

    public void setVolumeBeep(double volumeBeep) {
        this.volumeBeep = volumeBeep;
    }

    public double getVolumeVoz() {
        return volumeVoz;
    }

    public void setVolumeVoz(double volumeVoz) {
        this.volumeVoz = volumeVoz;
    }

    public boolean isLocalizacaoMouse() {
        return localizacaoMouse;
    }

    public void setLocalizacaoMouse(boolean localizacaoMouse) {
        this.localizacaoMouse = localizacaoMouse;
    }

    public boolean isEmissaoSonora() {
        return emissaoSonora;
    }

    public void setEmissaoSonora(boolean emissaoSonora) {
        this.emissaoSonora = emissaoSonora;
    }

    public int getNarrador() {
        return narrador;
    }

    public void setNarrador(int narrador) {
        this.narrador = narrador;
    }
}