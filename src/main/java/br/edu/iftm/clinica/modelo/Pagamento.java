package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * «entidade» Pagamento - Diagrama de Classes.
 * Associações: Contrato 1 (cobra, composição), Financeiro 0..1 (valida).
 *
 * Status: PENDENTE (cobrança gerada) -> PAGO (gateway aprovou) -> CONFIRMADO (financeiro validou)
 *         ou NAO_CONFIRMADO (gateway não aprovou) -> lembrete -> PENDENTE.
 */
@Entidade(tabela = "pagamento", chavePrimaria = "id")
public class Pagamento {

    public static final String PENDENTE = "PENDENTE";
    public static final String PAGO = "PAGO";
    public static final String NAO_CONFIRMADO = "NAO_CONFIRMADO";
    public static final String CONFIRMADO = "CONFIRMADO";

    private int id;
    private double valor;
    private LocalDate dataVencimento;
    private LocalDate dataPagamento;
    private String status;
    private String formaPagamento;
    private Contrato contrato;
    private Financeiro financeiro;

    /** Pagamento confirmado pelo financeiro. */
    public void confirmar() {
        if (!PAGO.equals(status)) {
            throw new IllegalStateException("O pagamento ainda não foi aprovado pelo gateway.");
        }
        status = CONFIRMADO;
    }

    /**
     * UC10 Enviar lembrete de cobrança (inclui UC21 Notificar responsável).
     * A cobrança volta a aguardar pagamento ("Efetuar pagamento online").
     */
    public Notificacao gerarLembrete() {
        if (CONFIRMADO.equals(status)) {
            throw new IllegalStateException("Este pagamento já está confirmado.");
        }
        status = PENDENTE;
        formaPagamento = null;
        dataPagamento = null;
        Responsavel responsavel = contrato.getResponsavel();
        String vencimento = dataVencimento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        Notificacao lembrete = new Notificacao(responsavel, Notificacao.LEMBRETE_COBRANCA,
                String.format(Locale.forLanguageTag("pt-BR"),
                        "Lembrete: a cobrança de R$ %.2f com vencimento em %s ainda não foi confirmada. Acesse o sistema para efetuar o pagamento.",
                        valor, vencimento));
        responsavel.getNotificacoes().add(lembrete);
        return lembrete;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public double getValor() { return valor; }
    public void setValor(double valor) { this.valor = valor; }
    public LocalDate getDataVencimento() { return dataVencimento; }
    public void setDataVencimento(LocalDate dataVencimento) { this.dataVencimento = dataVencimento; }
    public LocalDate getDataPagamento() { return dataPagamento; }
    public void setDataPagamento(LocalDate dataPagamento) { this.dataPagamento = dataPagamento; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFormaPagamento() { return formaPagamento; }
    public void setFormaPagamento(String formaPagamento) { this.formaPagamento = formaPagamento; }
    public Contrato getContrato() { return contrato; }
    public void setContrato(Contrato contrato) { this.contrato = contrato; }
    public Financeiro getFinanceiro() { return financeiro; }
    public void setFinanceiro(Financeiro financeiro) { this.financeiro = financeiro; }
}
