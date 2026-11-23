package com.mycompany.digital_acess_project.model;

/** Representa uma linha da tabela atalho_global. */
public class AtalhoGlobal {

    private int idAtalho;
    private int idConfiguracao;
    private String acao;
    private String teclaModificadora;
    private String teclaAcao;

    public AtalhoGlobal() {
    }

    public AtalhoGlobal(int idConfiguracao, String acao,
                        String teclaModificadora, String teclaAcao) {
        this.idConfiguracao = idConfiguracao;
        this.acao = acao;
        this.teclaModificadora = teclaModificadora;
        this.teclaAcao = teclaAcao;
    }

    public int getIdAtalho() { return idAtalho; }
    public void setIdAtalho(int idAtalho) { this.idAtalho = idAtalho; }
    public int getIdConfiguracao() { return idConfiguracao; }
    public void setIdConfiguracao(int idConfiguracao) { this.idConfiguracao = idConfiguracao; }
    public String getAcao() { return acao; }
    public void setAcao(String acao) { this.acao = acao; }
    public String getTeclaModificadora() { return teclaModificadora; }
    public void setTeclaModificadora(String teclaModificadora) { this.teclaModificadora = teclaModificadora; }
    public String getTeclaAcao() { return teclaAcao; }
    public void setTeclaAcao(String teclaAcao) { this.teclaAcao = teclaAcao; }
}
