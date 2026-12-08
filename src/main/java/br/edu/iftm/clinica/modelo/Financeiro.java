package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» Financeiro (extends Funcionario) - Diagrama de Classes.
 * Associação: valida 0..* Pagamento.
 */
@Entidade(tabela = "funcionario", chavePrimaria = "id")
public class Financeiro extends Funcionario {

    private List<Pagamento> pagamentos = new ArrayList<>();

    public Financeiro() {
        setCargo(FINANCEIRO);
    }

    /** UC07 Gerar cobrança - "Gerar cobrança no sistema". */
    public Pagamento gerarCobranca(Contrato contrato, LocalDate dataVencimento) {
        if (!Contrato.ATIVO.equals(contrato.getStatus())) {
            throw new IllegalStateException("A cobrança só pode ser gerada para contratos aceitos (ativos).");
        }
        if (dataVencimento == null) {
            throw new IllegalArgumentException("Informe a data de vencimento.");
        }
        Pagamento pagamento = new Pagamento();
        pagamento.setContrato(contrato);
        pagamento.setValor(contrato.getValorMensal());
        pagamento.setDataVencimento(dataVencimento);
        pagamento.setStatus(Pagamento.PENDENTE);
        contrato.getPagamentos().add(pagamento);
        return pagamento;
    }

    /** UC09 Validar pagamento - decisão "Pagamento confirmado?". */
    public boolean validarPagamento(Pagamento pagamento) {
        if (Pagamento.PAGO.equals(pagamento.getStatus())) {
            pagamento.confirmar();
            pagamento.setFinanceiro(this);
            pagamentos.add(pagamento);
            return true;
        }
        return false;
    }

    /** UC10 Enviar lembrete de cobrança - quando o pagamento não foi confirmado. */
    public void enviarLembrete(Pagamento pagamento) {
        pagamento.gerarLembrete();
    }

    public List<Pagamento> getPagamentos() { return pagamentos; }
    public void setPagamentos(List<Pagamento> pagamentos) { this.pagamentos = pagamentos; }
}
