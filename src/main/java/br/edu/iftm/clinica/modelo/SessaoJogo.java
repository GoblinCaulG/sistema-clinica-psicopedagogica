package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDateTime;

/**
 * «entidade» SessaoJogo - classe de associação entre Sessao e JogoDigital.
 * Registra o resultado de cada jogo digital aplicado (RF13).
 */
@Entidade(tabela = "sessao_jogo", chavePrimaria = "id")
public class SessaoJogo {

    private int id;
    private String resultado;
    private LocalDateTime dataAplicacao;
    private Sessao sessao;
    private JogoDigital jogo;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getResultado() { return resultado; }
    public void setResultado(String resultado) { this.resultado = resultado; }
    public LocalDateTime getDataAplicacao() { return dataAplicacao; }
    public void setDataAplicacao(LocalDateTime dataAplicacao) { this.dataAplicacao = dataAplicacao; }
    public Sessao getSessao() { return sessao; }
    public void setSessao(Sessao sessao) { this.sessao = sessao; }
    public JogoDigital getJogo() { return jogo; }
    public void setJogo(JogoDigital jogo) { this.jogo = jogo; }
}
