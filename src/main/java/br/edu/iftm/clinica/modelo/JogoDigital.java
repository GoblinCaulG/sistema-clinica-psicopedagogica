package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.text.Normalizer;
import java.time.LocalDateTime;

/**
 * «entidade» JogoDigital - Diagrama de Classes.
 * Associação com Sessao (0..*) pela classe de associação SessaoJogo.
 */
@Entidade(tabela = "jogo_digital", chavePrimaria = "id")
public class JogoDigital {

    private int id;
    private String nome;
    private String habilidadeTrabalhada;
    private String faixaEtaria;

    /** UC13 Aplicar jogos digitais: registra a aplicação do jogo na sessão (SessaoJogo). */
    public void executar(Sessao sessao, String resultado) {
        if (!Sessao.EM_ANDAMENTO.equals(sessao.getStatus())) {
            throw new IllegalStateException("Os jogos só podem ser aplicados com a sessão em andamento.");
        }
        SessaoJogo aplicacao = new SessaoJogo();
        aplicacao.setSessao(sessao);
        aplicacao.setJogo(this);
        aplicacao.setDataAplicacao(LocalDateTime.now());
        aplicacao.setResultado(resultado == null || resultado.isBlank() ? "Aplicado (sem resultado registrado)" : resultado.trim());
        sessao.getJogosAplicados().add(aplicacao);
    }

    /** Nome do arquivo do jogo em static/js/jogos (ex.: "Memória das Cores" -> "memoria-das-cores"). */
    public String getArquivo() {
        if (nome == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase().trim().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getHabilidadeTrabalhada() { return habilidadeTrabalhada; }
    public void setHabilidadeTrabalhada(String habilidadeTrabalhada) { this.habilidadeTrabalhada = habilidadeTrabalhada; }
    public String getFaixaEtaria() { return faixaEtaria; }
    public void setFaixaEtaria(String faixaEtaria) { this.faixaEtaria = faixaEtaria; }
}
