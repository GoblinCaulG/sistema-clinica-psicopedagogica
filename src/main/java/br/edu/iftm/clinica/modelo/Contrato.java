package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» Contrato - Diagrama de Classes.
 * Associações: Responsavel 1 (assina), Crianca 1 (refere-se a), cobra 0..* Pagamento (composição).
 * Um contrato recém-gerado ainda não tem cobranças: elas surgem depois do aceite (UC07 Gerar cobrança).
 */
@Entidade(tabela = "contrato", chavePrimaria = "id")
public class Contrato {

    public static final String PENDENTE = "PENDENTE";
    public static final String ATIVO = "ATIVO";
    public static final String ENCERRADO = "ENCERRADO";

    private int id;
    private LocalDate dataEmissao;
    private double valorMensal;
    private boolean aceito;
    private String status;
    private Responsavel responsavel;
    private Crianca crianca;
    private List<Pagamento> pagamentos = new ArrayList<>();

    /** UC05 Gerar contrato digital: emitido hoje, aguardando o aceite do responsável. */
    public void gerar() {
        dataEmissao = LocalDate.now();
        aceito = false;
        status = PENDENTE;
    }

    /** UC06 Aceitar contrato digital. */
    public void aceitar() {
        if (!PENDENTE.equals(status)) {
            throw new IllegalStateException("Este contrato não está aguardando aceite.");
        }
        aceito = true;
        status = ATIVO;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public LocalDate getDataEmissao() { return dataEmissao; }
    public void setDataEmissao(LocalDate dataEmissao) { this.dataEmissao = dataEmissao; }
    public double getValorMensal() { return valorMensal; }
    public void setValorMensal(double valorMensal) { this.valorMensal = valorMensal; }
    public boolean isAceito() { return aceito; }
    public void setAceito(boolean aceito) { this.aceito = aceito; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Responsavel getResponsavel() { return responsavel; }
    public void setResponsavel(Responsavel responsavel) { this.responsavel = responsavel; }
    public Crianca getCrianca() { return crianca; }
    public void setCrianca(Crianca crianca) { this.crianca = crianca; }
    public List<Pagamento> getPagamentos() { return pagamentos; }
    public void setPagamentos(List<Pagamento> pagamentos) { this.pagamentos = pagamentos; }
}
