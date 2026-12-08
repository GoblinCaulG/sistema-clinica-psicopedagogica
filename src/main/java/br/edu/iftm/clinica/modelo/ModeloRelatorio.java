package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» ModeloRelatorio - Diagrama de Classes.
 * Associação: padroniza 0..* RelatorioEvolucao. Os campos ficam separados por ";".
 */
@Entidade(tabela = "modelo_relatorio", chavePrimaria = "id")
public class ModeloRelatorio {

    private int id;
    private String nome;
    private String campos;

    /** Gera um novo relatório padronizado por este modelo (estado inicial: Não Iniciado). */
    public RelatorioEvolucao gerarRelatorio() {
        RelatorioEvolucao relatorio = new RelatorioEvolucao();
        relatorio.setModelo(this);
        relatorio.setDataCriacao(LocalDateTime.now());
        relatorio.setStatus(StatusRelatorio.NAO_INICIADO);
        return relatorio;
    }

    public List<String> getListaCampos() {
        List<String> lista = new ArrayList<>();
        if (campos != null) {
            for (String campo : campos.split(";")) {
                if (!campo.isBlank()) {
                    lista.add(campo.trim());
                }
            }
        }
        return lista;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCampos() { return campos; }
    public void setCampos(String campos) { this.campos = campos; }
}
