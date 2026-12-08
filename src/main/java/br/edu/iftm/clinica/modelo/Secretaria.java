package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * «entidade» Secretaria (extends Funcionario) - Diagrama de Classes.
 * Associação: registra 0..* Agendamento.
 */
@Entidade(tabela = "funcionario", chavePrimaria = "id")
public class Secretaria extends Funcionario {

    private List<Agendamento> agendamentos = new ArrayList<>();

    public Secretaria() {
        setCargo(SECRETARIA);
    }

    /** UC02 Manter cadastro de criança e responsável. */
    public Crianca cadastrarCrianca(Responsavel responsavel, String nome, LocalDate dataNascimento,
                                    String diagnostico, String observacoes) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Informe o nome da criança.");
        }
        Crianca crianca = new Crianca();
        crianca.setNome(nome.trim());
        crianca.setDataNascimento(dataNascimento);
        crianca.setDiagnostico(diagnostico);
        crianca.setObservacoes(observacoes);
        crianca.setResponsavel(responsavel);
        responsavel.getCriancas().add(crianca);
        return crianca;
    }

    /** UC03 Agendar sessão: registra o agendamento solicitado pelo responsável (há horário disponível). */
    public Agendamento agendarSessao(Agendamento solicitado) {
        if (!Agendamento.SOLICITADO.equals(solicitado.getStatus())
                && !Agendamento.HORARIO_PROPOSTO.equals(solicitado.getStatus())) {
            throw new IllegalStateException("Este agendamento já foi registrado.");
        }
        solicitado.setSecretaria(this);
        solicitado.setStatus(Agendamento.AGENDADO);
        agendamentos.add(solicitado);
        return solicitado;
    }

    /** UC03 Agendar sessão: novo agendamento para uma criança já cadastrada. */
    public Agendamento agendarSessao(Crianca crianca, LocalDateTime dataHora) {
        if (dataHora == null || dataHora.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Escolha uma data e horário futuros.");
        }
        Agendamento agendamento = new Agendamento();
        agendamento.setCrianca(crianca);
        agendamento.setDataHora(dataHora);
        agendamento.setSecretaria(this);
        agendamento.setStatus(Agendamento.AGENDADO);
        crianca.getAgendamentos().add(agendamento);
        agendamentos.add(agendamento);
        return agendamento;
    }

    /** UC05 Gerar contrato digital. */
    public Contrato gerarContrato(Responsavel responsavel, Crianca crianca, double valorMensal) {
        if (crianca.getResponsavel() == null || crianca.getResponsavel().getId() != responsavel.getId()) {
            throw new IllegalArgumentException("A criança não está vinculada a este responsável.");
        }
        if (valorMensal <= 0) {
            throw new IllegalArgumentException("Informe um valor mensal maior que zero.");
        }
        Contrato contrato = new Contrato();
        contrato.setResponsavel(responsavel);
        contrato.setCrianca(crianca);
        contrato.setValorMensal(valorMensal);
        contrato.gerar();
        responsavel.getContratos().add(contrato);
        crianca.getContratos().add(contrato);
        return contrato;
    }

    public List<Agendamento> getAgendamentos() { return agendamentos; }
    public void setAgendamentos(List<Agendamento> agendamentos) { this.agendamentos = agendamentos; }
}
