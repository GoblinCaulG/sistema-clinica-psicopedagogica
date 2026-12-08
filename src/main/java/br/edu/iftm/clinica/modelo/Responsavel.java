package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» Responsavel - Diagrama de Classes.
 * Associações: responde por 1..* Crianca, assina 0..* Contrato, recebe 0..* Notificacao.
 */
@Entidade(tabela = "responsavel", chavePrimaria = "id")
public class Responsavel extends Pessoa {

    private String parentesco;
    private String endereco;
    private List<Crianca> criancas = new ArrayList<>();
    private List<Contrato> contratos = new ArrayList<>();
    private List<Notificacao> notificacoes = new ArrayList<>();

    /** UC01 Solicitar atendimento: gera um Agendamento SOLICITADO para a criança. */
    public void solicitarAtendimento(Crianca crianca, LocalDateTime dataHoraDesejada) {
        if (crianca == null) {
            throw new IllegalArgumentException("Informe a criança que será atendida.");
        }
        if (dataHoraDesejada == null || dataHoraDesejada.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Escolha uma data e horário futuros.");
        }
        if (!criancas.contains(crianca)) {
            criancas.add(crianca);
        }
        crianca.setResponsavel(this);
        Agendamento agendamento = new Agendamento();
        agendamento.setCrianca(crianca);
        agendamento.setDataHora(dataHoraDesejada);
        agendamento.setStatus(Agendamento.SOLICITADO);
        crianca.getAgendamentos().add(agendamento);
    }

    /** UC06 Aceitar contrato digital. */
    public void aceitarContrato(Contrato contrato) {
        verificarTitular(contrato.getResponsavel());
        contrato.aceitar();
    }

    /** UC08 Efetuar pagamento online: registra a forma de pagamento escolhida. */
    public void efetuarPagamento(Pagamento pagamento, String formaPagamento) {
        verificarTitular(pagamento.getContrato().getResponsavel());
        if (!Pagamento.PENDENTE.equals(pagamento.getStatus())) {
            throw new IllegalStateException("Esta cobrança não está aguardando pagamento.");
        }
        if (formaPagamento == null || formaPagamento.isBlank()) {
            throw new IllegalArgumentException("Escolha a forma de pagamento.");
        }
        pagamento.setFormaPagamento(formaPagamento);
        pagamento.setDataPagamento(java.time.LocalDate.now());
    }

    private void verificarTitular(Responsavel outro) {
        if (outro == null || outro.getId() != getId()) {
            throw new IllegalStateException("Este registro pertence a outro responsável.");
        }
    }

    public String getParentesco() { return parentesco; }
    public void setParentesco(String parentesco) { this.parentesco = parentesco; }
    public String getEndereco() { return endereco; }
    public void setEndereco(String endereco) { this.endereco = endereco; }
    public List<Crianca> getCriancas() { return criancas; }
    public void setCriancas(List<Crianca> criancas) { this.criancas = criancas; }
    public List<Contrato> getContratos() { return contratos; }
    public void setContratos(List<Contrato> contratos) { this.contratos = contratos; }
    public List<Notificacao> getNotificacoes() { return notificacoes; }
    public void setNotificacoes(List<Notificacao> notificacoes) { this.notificacoes = notificacoes; }
}
