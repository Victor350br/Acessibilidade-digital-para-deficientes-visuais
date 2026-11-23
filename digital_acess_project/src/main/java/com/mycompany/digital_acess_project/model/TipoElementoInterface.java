package com.mycompany.digital_acess_project.model;

/** Representa uma linha da tabela tipo_elemento_interface. */
public class TipoElementoInterface {

    private int idTipoElemento;
    private String nome;
    private String arquivoAudioEfeito;

    public TipoElementoInterface() {
    }

    public TipoElementoInterface(String nome, String arquivoAudioEfeito) {
        this.nome = nome;
        this.arquivoAudioEfeito = arquivoAudioEfeito;
    }

    public int getIdTipoElemento() { return idTipoElemento; }
    public void setIdTipoElemento(int idTipoElemento) { this.idTipoElemento = idTipoElemento; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getArquivoAudioEfeito() { return arquivoAudioEfeito; }
    public void setArquivoAudioEfeito(String arquivoAudioEfeito) { this.arquivoAudioEfeito = arquivoAudioEfeito; }
}
