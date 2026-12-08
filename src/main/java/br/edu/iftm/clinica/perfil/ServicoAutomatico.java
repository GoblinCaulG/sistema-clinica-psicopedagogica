package br.edu.iftm.clinica.perfil;

import java.lang.annotation.*;

/**
 * Estereótipo «servicoAutomatico» do PerfilClinica (Diagrama de Perfil).
 * Estende a metaclasse Operation. Tags: gatilho, tempoMaximoSeg.
 * Restrição {tempoMaximoSeg <= 60}. Aplicado em RelatorioEvolucao.publicar(),
 * RelatorioController.publicarAutomaticamente(), NotificacaoService.enviarNotificacao()
 * e GatewayPagamentoService.processarPagamento().
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ServicoAutomatico {
    String gatilho();
    int tempoMaximoSeg() default 60;
}
