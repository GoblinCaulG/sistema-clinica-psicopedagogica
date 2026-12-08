package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * «entidade» Agendamento - Diagrama de Classes.
 * Associações: Crianca 1 (possui), Secretaria 0..1 (registra), origina 0..1 Sessao.
 * A secretaria fica vazia enquanto o agendamento está apenas SOLICITADO pelo responsável.
 */
@Entidade(tabela = "agendamento", chavePrimaria = "id")
public class Agendamento {

    public static final String SOLICITADO = "SOLICITADO";
    public static final String HORARIO_PROPOSTO = "HORARIO_PROPOSTO";
    public static final String AGENDADO = "AGENDADO";
    public static final String CONFIRMADO = "CONFIRMADO";
    public static final String CANCELADO = "CANCELADO";

    private int id;
    private LocalDateTime dataHora;
    private String status;
    private Crianca crianca;
    private Secretaria secretaria;
    private Sessao sessao;

    /** UC11 Confirmar agendamento (inclui UC21 Notificar responsável). */
    public void confirmar() {
        if (!AGENDADO.equals(status)) {
            throw new IllegalStateException("Só é possível confirmar agendamentos registrados pela secretaria.");
        }
        status = CONFIRMADO;
        Responsavel responsavel = crianca.getResponsavel();
        String quando = dataHora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm"));
        responsavel.getNotificacoes().add(new Notificacao(responsavel, Notificacao.AGENDAMENTO,
                "A sessão de " + crianca.getNome() + " está confirmada para " + quando + "."));
    }

    public void cancelar() {
        if (sessao != null) {
            throw new IllegalStateException("A sessão deste agendamento já foi realizada.");
        }
        status = CANCELADO;
    }

    /** UC04 Propor novo horário (quando não há horário disponível). */
    public void remarcar(LocalDateTime novaDataHora) {
        if (CONFIRMADO.equals(status) || CANCELADO.equals(status)) {
            throw new IllegalStateException("Este agendamento não pode mais ser remarcado.");
        }
        if (novaDataHora == null || novaDataHora.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Escolha uma data e horário futuros.");
        }
        dataHora = novaDataHora;
        if (SOLICITADO.equals(status) || HORARIO_PROPOSTO.equals(status)) {
            // UC04 Propor novo horário: o novo horário é proposto ao responsável (RF04 e RF21).
            status = HORARIO_PROPOSTO;
            Responsavel responsavel = crianca.getResponsavel();
            String quando = dataHora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm"));
            responsavel.getNotificacoes().add(new Notificacao(responsavel, Notificacao.AGENDAMENTO,
                    "O horário pedido para " + crianca.getNome() + " não estava disponível. A secretaria propôs um novo horário: "
                            + quando + "."));
        }
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Crianca getCrianca() { return crianca; }
    public void setCrianca(Crianca crianca) { this.crianca = crianca; }
    public Secretaria getSecretaria() { return secretaria; }
    public void setSecretaria(Secretaria secretaria) { this.secretaria = secretaria; }
    public Sessao getSessao() { return sessao; }
    public void setSessao(Sessao sessao) { this.sessao = sessao; }
}
