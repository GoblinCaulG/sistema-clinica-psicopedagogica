package br.edu.iftm.clinica.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de unidade (JUnit) de login, solicitação, remarcação e confirmação de agendamento:
 * UC00, UC01, UC04 e UC11.
 */
class AgendamentoTest {

    @Test
    @DisplayName("CTU18 - Login: senha certa entra; senha errada ou vazia não entra (senha com BCrypt)")
    void ctu18Autenticar() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        maria.setSenha(BCrypt.hashpw("123456", BCrypt.gensalt(4)));

        assertTrue(maria.autenticar("123456"));
        assertFalse(maria.autenticar("654321"));
        assertFalse(maria.autenticar(""));
        assertFalse(maria.getSenha().contains("123456"), "A senha não pode ser guardada em texto puro");
    }

    @Test
    @DisplayName("CTU19 - Solicitar atendimento cria um agendamento Solicitado; data no passado é recusada")
    void ctu19SolicitarAtendimento() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Crianca lucas = Cenario.crianca(maria);

        assertThrows(IllegalArgumentException.class,
                () -> maria.solicitarAtendimento(lucas, LocalDateTime.now().minusDays(1)));
        maria.solicitarAtendimento(lucas, LocalDateTime.now().plusDays(7));

        assertEquals(1, lucas.getAgendamentos().size());
        assertEquals(Agendamento.SOLICITADO, lucas.getAgendamentos().get(0).getStatus());
    }

    @Test
    @DisplayName("CTU20 - Propor novo horário: fica Horário Proposto e o responsável é avisado")
    void ctu20ProporNovoHorario() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Agendamento a = new Agendamento();
        a.setCrianca(Cenario.crianca(maria));
        a.setStatus(Agendamento.SOLICITADO);

        a.remarcar(LocalDateTime.now().plusDays(10));

        assertEquals(Agendamento.HORARIO_PROPOSTO, a.getStatus());
        assertEquals(Notificacao.AGENDAMENTO, maria.getNotificacoes().get(0).getTipo());
        assertThrows(IllegalArgumentException.class, () -> a.remarcar(LocalDateTime.now().minusHours(1)));
    }

    @Test
    @DisplayName("CTU21 - Confirmar agendamento: só agendamento Agendado é confirmado, e o responsável é avisado")
    void ctu21ConfirmarAgendamento() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Agendamento a = new Agendamento();
        a.setCrianca(Cenario.crianca(maria));
        a.setDataHora(LocalDateTime.now().plusDays(3));
        a.setStatus(Agendamento.SOLICITADO);
        assertThrows(IllegalStateException.class, a::confirmar);

        a.setStatus(Agendamento.AGENDADO);
        a.confirmar();

        assertEquals(Agendamento.CONFIRMADO, a.getStatus());
        assertEquals(1, maria.getNotificacoes().size());
    }
}
