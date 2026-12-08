package br.edu.iftm.clinica.modelo;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Monta objetos de teste (o mesmo cenário do Diagrama de Objetos: maria, lucas, contrato, sessão). */
final class Cenario {

    private Cenario() {
    }

    static Responsavel responsavel(int id, String nome) {
        Responsavel r = new Responsavel();
        r.setId(id);
        r.setNome(nome);
        return r;
    }

    static Crianca crianca(Responsavel responsavel) {
        Crianca c = new Crianca();
        c.setId(1);
        c.setNome("Lucas");
        c.setResponsavel(responsavel);
        return c;
    }

    static Contrato contratoAtivo(Responsavel responsavel) {
        Contrato contrato = new Contrato();
        contrato.setResponsavel(responsavel);
        contrato.setCrianca(crianca(responsavel));
        contrato.setValorMensal(450.0);
        contrato.gerar();
        contrato.aceitar();
        return contrato;
    }

    static Pagamento cobranca(Responsavel responsavel) {
        return new Financeiro().gerarCobranca(contratoAtivo(responsavel), LocalDate.now().plusDays(10));
    }

    static ModeloRelatorio modeloPadrao() {
        ModeloRelatorio modelo = new ModeloRelatorio();
        modelo.setCampos("Comportamento;Atenção;Evolução");
        return modelo;
    }

    /** Relatório já aberto (Em Elaboração) de uma sessão da criança. */
    static RelatorioEvolucao relatorioEmElaboracao(Responsavel responsavel) {
        Agendamento agendamento = new Agendamento();
        agendamento.setCrianca(crianca(responsavel));
        Sessao sessao = new Sessao();
        sessao.setAgendamento(agendamento);
        sessao.setDataHora(LocalDateTime.now());
        RelatorioEvolucao relatorio = modeloPadrao().gerarRelatorio();
        relatorio.setSessao(sessao);
        relatorio.abrirModeloPadrao();
        return relatorio;
    }
}
