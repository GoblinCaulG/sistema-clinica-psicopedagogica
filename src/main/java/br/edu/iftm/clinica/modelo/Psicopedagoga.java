package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» Psicopedagoga (extends Funcionario) - Diagrama de Classes.
 * Associação: conduz 0..* Sessao.
 */
@Entidade(tabela = "funcionario", chavePrimaria = "id")
public class Psicopedagoga extends Funcionario {

    private String registroProfissional;
    private List<Sessao> sessoes = new ArrayList<>();

    public Psicopedagoga() {
        setCargo(PSICOPEDAGOGA);
    }

    /**
     * UC12 Registrar sessão - "Iniciar sessão no sistema" (Diagrama de Atividades).
     * A sessão produz o relatório de evolução, gerado pelo modelo padrão (Não Iniciado).
     */
    public Sessao iniciarSessao(Agendamento agendamento, ModeloRelatorio modelo) {
        if (!Agendamento.CONFIRMADO.equals(agendamento.getStatus())) {
            throw new IllegalStateException("Só é possível iniciar sessões de agendamentos confirmados.");
        }
        if (agendamento.getSessao() != null) {
            throw new IllegalStateException("A sessão deste agendamento já foi iniciada.");
        }
        Sessao sessao = new Sessao();
        sessao.setAgendamento(agendamento);
        sessao.setPsicopedagoga(this);
        sessao.iniciar();
        RelatorioEvolucao relatorio = modelo.gerarRelatorio();
        relatorio.setSessao(sessao);
        sessao.setRelatorio(relatorio);
        agendamento.setSessao(sessao);
        sessoes.add(sessao);
        return sessao;
    }

    public String getRegistroProfissional() { return registroProfissional; }
    public void setRegistroProfissional(String registroProfissional) { this.registroProfissional = registroProfissional; }
    public List<Sessao> getSessoes() { return sessoes; }
    public void setSessoes(List<Sessao> sessoes) { this.sessoes = sessoes; }
}
