package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» Sessao - Diagrama de Classes.
 * Associações: Agendamento 1 (origina), Psicopedagoga 1 (conduz),
 * produz 1 RelatorioEvolucao (composição), 0..* JogoDigital via SessaoJogo.
 */
@Entidade(tabela = "sessao", chavePrimaria = "id")
public class Sessao {

    public static final String EM_ANDAMENTO = "EM_ANDAMENTO";
    public static final String ENCERRADA = "ENCERRADA";

    private int id;
    private LocalDateTime dataHora;
    private int duracaoMin;
    private String status;
    private Agendamento agendamento;
    private Psicopedagoga psicopedagoga;
    private RelatorioEvolucao relatorio;
    private List<SessaoJogo> jogosAplicados = new ArrayList<>();

    public void iniciar() {
        dataHora = LocalDateTime.now();
        status = EM_ANDAMENTO;
    }

    /**
     * Encerra a sessão. Transição "encerrarSessao / abrirModeloPadrao()" do Diagrama de Estados:
     * o relatório passa de Não Iniciado para Em Elaboração.
     */
    public void encerrar() {
        if (!EM_ANDAMENTO.equals(status)) {
            throw new IllegalStateException("A sessão não está em andamento.");
        }
        status = ENCERRADA;
        long minutos = Duration.between(dataHora, LocalDateTime.now()).toMinutes();
        duracaoMin = (int) Math.max(1, minutos);
        if (relatorio != null) {
            relatorio.abrirModeloPadrao();
        }
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public int getDuracaoMin() { return duracaoMin; }
    public void setDuracaoMin(int duracaoMin) { this.duracaoMin = duracaoMin; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Agendamento getAgendamento() { return agendamento; }
    public void setAgendamento(Agendamento agendamento) { this.agendamento = agendamento; }
    public Psicopedagoga getPsicopedagoga() { return psicopedagoga; }
    public void setPsicopedagoga(Psicopedagoga psicopedagoga) { this.psicopedagoga = psicopedagoga; }
    public RelatorioEvolucao getRelatorio() { return relatorio; }
    public void setRelatorio(RelatorioEvolucao relatorio) { this.relatorio = relatorio; }
    public List<SessaoJogo> getJogosAplicados() { return jogosAplicados; }
    public void setJogosAplicados(List<SessaoJogo> jogosAplicados) { this.jogosAplicados = jogosAplicados; }
}
