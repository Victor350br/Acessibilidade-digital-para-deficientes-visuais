package com.mycompany.digital_acess_project.model;

/** Metadados transitórios; nomes de controles não são persistidos no banco. */
public record ElementoDetectado(Tipo tipo, String identidade, String nome,
                               String papelOriginal, boolean habilitado) {
    public ElementoDetectado(Tipo tipo, String identidade) {
        this(tipo, identidade, "", "", true);
    }
    public boolean mesmoControle(ElementoDetectado outro) {
        return outro != null && tipo == outro.tipo && identidade.equals(outro.identidade);
    }
    public enum Tipo { BOTAO, LINK, CAMPO_TEXTO, IMAGEM }
}
