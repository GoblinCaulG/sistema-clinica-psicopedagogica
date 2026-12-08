package br.edu.iftm.clinica.servicos;

import br.edu.iftm.clinica.modelo.Pagamento;
import br.edu.iftm.clinica.perfil.ServicoAutomatico;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * «servicoAutomatico» GatewayPagamentoService - integração com o Gateway de Pagamento «externo»
 * (Diagrama de Componentes / Instalação). Nesta versão o gateway é simulado:
 * - PIX: aprovado na hora;
 * - CARTAO: aprovado se o número do cartão for válido (algoritmo de Luhn). O número não é guardado (LGPD);
 * - BOLETO: aguardando compensação bancária, por isso não é aprovado na hora.
 */
@Service
public class GatewayPagamentoService {

    public static final String PIX = "PIX";
    public static final String CARTAO = "CARTAO";
    public static final String BOLETO = "BOLETO";

    private static final Logger LOG = LoggerFactory.getLogger(GatewayPagamentoService.class);

    @ServicoAutomatico(gatilho = "pagamento online efetuado pelo responsável", tempoMaximoSeg = 30)
    public boolean processarPagamento(Pagamento pagamento, String numeroCartao) {
        boolean aprovado;
        switch (pagamento.getFormaPagamento()) {
            case PIX -> aprovado = true;
            case CARTAO -> aprovado = cartaoValido(numeroCartao);
            default -> aprovado = false;
        }
        pagamento.setStatus(aprovado ? Pagamento.PAGO : Pagamento.NAO_CONFIRMADO);
        LOG.info("[Gateway de Pagamento] cobrança #{} via {}: {}", pagamento.getId(), pagamento.getFormaPagamento(),
                aprovado ? "aprovada" : "não aprovada");
        return aprovado;
    }

    private boolean cartaoValido(String numero) {
        if (numero == null) {
            return false;
        }
        String digitos = numero.replaceAll("\\D", "");
        if (digitos.length() < 13 || digitos.length() > 19) {
            return false;
        }
        int soma = 0;
        boolean dobrar = false;
        for (int i = digitos.length() - 1; i >= 0; i--) {
            int d = digitos.charAt(i) - '0';
            if (dobrar) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            soma += d;
            dobrar = !dobrar;
        }
        return soma % 10 == 0;
    }
}
