package br.edu.iftm.clinica.modelo;

/**
 * «enumeration» StatusRelatorio - Diagrama de Classes / Diagrama de Estados.
 */
public enum StatusRelatorio {
    NAO_INICIADO("Não Iniciado"),
    EM_ELABORACAO("Em Elaboração"),
    FINALIZADO("Finalizado"),
    DISPONIVEL("Disponível"),
    VISUALIZADO("Visualizado");

    private final String descricao;

    StatusRelatorio(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
