package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.DadoSensivel;
import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» Crianca - Diagrama de Classes.
 * Associações: Responsavel 1 (responde por), possui 0..* Agendamento, 0..* Contrato (refere-se a).
 */
@Entidade(tabela = "crianca", chavePrimaria = "id")
public class Crianca {

    private int id;
    private String nome;
    private LocalDate dataNascimento;
    @DadoSensivel(nivelProtecao = "ALTO", baseLegalLGPD = "Art. 11, II, f - tutela da saúde")
    private String diagnostico;
    private String observacoes;
    private Responsavel responsavel;
    private List<Agendamento> agendamentos = new ArrayList<>();
    private List<Contrato> contratos = new ArrayList<>();

    public int getIdade() {
        if (dataNascimento == null) {
            return 0;
        }
        return Period.between(dataNascimento, LocalDate.now()).getYears();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public void setDataNascimento(LocalDate dataNascimento) { this.dataNascimento = dataNascimento; }
    public String getDiagnostico() { return diagnostico; }
    public void setDiagnostico(String diagnostico) { this.diagnostico = diagnostico; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public Responsavel getResponsavel() { return responsavel; }
    public void setResponsavel(Responsavel responsavel) { this.responsavel = responsavel; }
    public List<Agendamento> getAgendamentos() { return agendamentos; }
    public void setAgendamentos(List<Agendamento> agendamentos) { this.agendamentos = agendamentos; }
    public List<Contrato> getContratos() { return contratos; }
    public void setContratos(List<Contrato> contratos) { this.contratos = contratos; }
}
