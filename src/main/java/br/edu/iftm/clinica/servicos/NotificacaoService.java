package br.edu.iftm.clinica.servicos;

import br.edu.iftm.clinica.modelo.Notificacao;
import br.edu.iftm.clinica.perfil.ServicoAutomatico;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * «servicoAutomatico» NotificacaoService - Módulo de Notificações (Diagrama de Componentes).
 * UC21 Notificar responsável. A notificação fica disponível no Portal do Responsável e é
 * encaminhada ao Serviço de Mensagens (e-mail/WhatsApp), simulado aqui pelo registro em log.
 */
@Service
public class NotificacaoService {

    private static final Logger LOG = LoggerFactory.getLogger(NotificacaoService.class);

    @ServicoAutomatico(gatilho = "agendamento confirmado, lembrete de cobrança ou relatório disponível", tempoMaximoSeg = 60)
    public void enviarNotificacao(Notificacao notificacao) {
        notificacao.enviar();
        String destino = notificacao.getResponsavel().getEmail() == null
                ? "responsável #" + notificacao.getResponsavel().getId()
                : notificacao.getResponsavel().getEmail();
        LOG.info("[Serviço de Mensagens] {} -> {}: {}", notificacao.getTipo(), destino, notificacao.getMensagem());
    }
}
