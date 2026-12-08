package br.edu.iftm.clinica.controle;

import org.springframework.stereotype.Component;

import java.util.Map;

/** Textos amigáveis dos status, usados nas telas: ${@rotulos.texto(status)}. */
@Component("rotulos")
public class Rotulos {

    private static final Map<String, String> TEXTOS = Map.ofEntries(
            Map.entry("SOLICITADO", "Solicitado"),
            Map.entry("HORARIO_PROPOSTO", "Novo horário proposto"),
            Map.entry("AGENDADO", "Agendado"),
            Map.entry("CONFIRMADO", "Confirmado"),
            Map.entry("CANCELADO", "Cancelado"),
            Map.entry("EM_ANDAMENTO", "Em andamento"),
            Map.entry("ENCERRADA", "Encerrada"),
            Map.entry("PENDENTE", "Pendente"),
            Map.entry("ATIVO", "Ativo"),
            Map.entry("ENCERRADO", "Encerrado"),
            Map.entry("PAGO", "Pago - aguardando validação"),
            Map.entry("NAO_CONFIRMADO", "Não confirmado"),
            Map.entry("NAO_INICIADO", "Não Iniciado"),
            Map.entry("EM_ELABORACAO", "Em Elaboração"),
            Map.entry("FINALIZADO", "Finalizado"),
            Map.entry("DISPONIVEL", "Disponível"),
            Map.entry("VISUALIZADO", "Visualizado"),
            Map.entry("PIX", "PIX"),
            Map.entry("CARTAO", "Cartão de crédito"),
            Map.entry("BOLETO", "Boleto"),
            Map.entry("AGENDAMENTO", "Agendamento"),
            Map.entry("LEMBRETE_COBRANCA", "Lembrete de cobrança"),
            Map.entry("RELATORIO", "Relatório"),
            Map.entry("SECRETARIA", "Secretaria"),
            Map.entry("PSICOPEDAGOGA", "Psicopedagogia"),
            Map.entry("FINANCEIRO", "Financeiro"),
            Map.entry("RESPONSAVEL", "Responsável"));

    public String texto(Object status) {
        if (status == null) {
            return "";
        }
        String chave = status.toString();
        return TEXTOS.getOrDefault(chave, chave);
    }
}
