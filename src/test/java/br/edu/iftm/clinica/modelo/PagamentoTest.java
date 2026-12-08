package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.servicos.GatewayPagamentoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de unidade (JUnit) de contrato, cobrança e pagamento:
 * UC05/UC06 contrato, UC07 gerar cobrança, UC08 pagamento online (gateway simulado),
 * UC09 validar pagamento e UC10 lembrete de cobrança.
 */
class PagamentoTest {

    private final GatewayPagamentoService gateway = new GatewayPagamentoService();

    @Test
    @DisplayName("CTU10 - Contrato gerado fica Pendente e, aceito, fica Ativo (só uma vez)")
    void ctu10AceitarContrato() {
        Contrato contrato = new Contrato();
        contrato.gerar();
        assertEquals(Contrato.PENDENTE, contrato.getStatus());

        contrato.aceitar();

        assertEquals(Contrato.ATIVO, contrato.getStatus());
        assertTrue(contrato.isAceito());
        assertThrows(IllegalStateException.class, contrato::aceitar);
    }

    @Test
    @DisplayName("CTU11 - Cobrança só é gerada para contrato aceito, com o valor do contrato")
    void ctu11GerarCobranca() {
        Contrato pendente = new Contrato();
        pendente.gerar();
        Financeiro financeiro = new Financeiro();
        assertThrows(IllegalStateException.class, () -> financeiro.gerarCobranca(pendente, LocalDate.now()));

        Pagamento cobranca = Cenario.cobranca(Cenario.responsavel(1, "Maria"));

        assertEquals(Pagamento.PENDENTE, cobranca.getStatus());
        assertEquals(450.0, cobranca.getValor());
    }

    @Test
    @DisplayName("CTU12 - Gateway: PIX é aprovado na hora")
    void ctu12PixAprovado() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Pagamento p = Cenario.cobranca(maria);
        maria.efetuarPagamento(p, GatewayPagamentoService.PIX);

        assertTrue(gateway.processarPagamento(p, null));
        assertEquals(Pagamento.PAGO, p.getStatus());
    }

    @Test
    @DisplayName("CTU13 - Gateway: cartão válido é aprovado e cartão inválido é recusado")
    void ctu13Cartao() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Pagamento valido = Cenario.cobranca(maria);
        maria.efetuarPagamento(valido, GatewayPagamentoService.CARTAO);
        Pagamento invalido = Cenario.cobranca(maria);
        maria.efetuarPagamento(invalido, GatewayPagamentoService.CARTAO);

        assertTrue(gateway.processarPagamento(valido, "4111 1111 1111 1111"));
        assertFalse(gateway.processarPagamento(invalido, "1234 5678 9012 3456"));
        assertEquals(Pagamento.NAO_CONFIRMADO, invalido.getStatus());
    }

    @Test
    @DisplayName("CTU14 - Gateway: boleto não é aprovado na hora")
    void ctu14Boleto() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Pagamento p = Cenario.cobranca(maria);
        maria.efetuarPagamento(p, GatewayPagamentoService.BOLETO);

        assertFalse(gateway.processarPagamento(p, null));
        assertEquals(Pagamento.NAO_CONFIRMADO, p.getStatus());
    }

    @Test
    @DisplayName("CTU15 - Validar pagamento aprovado: fica Confirmado")
    void ctu15ValidarPagamentoAprovado() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Pagamento p = Cenario.cobranca(maria);
        maria.efetuarPagamento(p, GatewayPagamentoService.PIX);
        gateway.processarPagamento(p, null);

        assertTrue(new Financeiro().validarPagamento(p));
        assertEquals(Pagamento.CONFIRMADO, p.getStatus());
    }

    @Test
    @DisplayName("CTU16 - Pagamento não confirmado: lembrete volta a cobrança para Pendente e avisa o responsável")
    void ctu16LembreteDeCobranca() {
        Responsavel maria = Cenario.responsavel(1, "Maria");
        Pagamento p = Cenario.cobranca(maria);
        maria.efetuarPagamento(p, GatewayPagamentoService.BOLETO);
        gateway.processarPagamento(p, null);
        Financeiro financeiro = new Financeiro();

        assertFalse(financeiro.validarPagamento(p));
        financeiro.enviarLembrete(p);

        assertEquals(Pagamento.PENDENTE, p.getStatus());
        assertEquals(Notificacao.LEMBRETE_COBRANCA, maria.getNotificacoes().get(0).getTipo());
    }

    @Test
    @DisplayName("CTU17 - Responsável não paga cobrança de outro responsável")
    void ctu17SoOTitularPaga() {
        Pagamento daMaria = Cenario.cobranca(Cenario.responsavel(1, "Maria"));
        Responsavel outro = Cenario.responsavel(2, "Joana");

        assertThrows(IllegalStateException.class, () -> outro.efetuarPagamento(daMaria, GatewayPagamentoService.PIX));
    }
}
