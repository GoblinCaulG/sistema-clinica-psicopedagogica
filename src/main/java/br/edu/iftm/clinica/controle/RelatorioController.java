package br.edu.iftm.clinica.controle;

import br.edu.iftm.clinica.modelo.Notificacao;
import br.edu.iftm.clinica.modelo.RelatorioEvolucao;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.modelo.Sessao;
import br.edu.iftm.clinica.modelo.StatusRelatorio;
import br.edu.iftm.clinica.perfil.Controlador;
import br.edu.iftm.clinica.perfil.ServicoAutomatico;
import br.edu.iftm.clinica.persistencia.NotificacaoDAO;
import br.edu.iftm.clinica.persistencia.RelatorioDAO;
import br.edu.iftm.clinica.persistencia.ResponsavelDAO;
import br.edu.iftm.clinica.persistencia.SessaoDAO;
import br.edu.iftm.clinica.persistencia.SessaoJogoDAO;
import br.edu.iftm.clinica.servicos.NotificacaoService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * «controlador» RelatorioController - Módulo de Relatórios (Diagrama de Componentes).
 * Telas «boundary»: TelaRelatorio (psicopedagoga) e PortalResponsavel (acesso e histórico).
 *
 * Implementa o Diagrama de Sequência "Relatório de Evolução" e o Diagrama de Comunicação
 * equivalente, com a mesma numeração de mensagens:
 * <pre>
 *  1       abrirModeloRelatorio(idSessao)               retorno: modeloDeRelatorio
 *  loop [relatório incompleto]
 *  2       salvarRascunho(id, dados)                    retorno: rascunhoSalvo
 *  2.1       relatorio.preencherCampos(valores)
 *  2.2       relatorio.salvarRascunho()
 *  3       finalizarRelatorio(id, dados)                retorno: confirmacaoDeFinalizacao
 *  3.1       relatorio.preencherCampos(valores)
 *  3.2       relatorio.finalizar()
 *  3.3       armazenarNoHistorico(relatorio)
 *  4       publicarAutomaticamente()                    «servicoAutomatico», after(30 s)
 *  4.1       relatorio.publicar()
 *  4.2       notificacaoService.enviarNotificacao(notificacao)
 *  4.2.1       NotificacaoService -> Responsável: notificarRelatorioDisponivel(mensagem) (assíncrona)
 *  opt [responsável acessa o relatório]
 *  5       acessarRelatorio(id)                         retorno: dadosDoRelatorio
 *  5.1       relatorio.registrarVisualizacao()
 *  5.2       registrarAcessoNoHistorico(relatorio)
 * </pre>
 */
@Controller
@Controlador(rotaBase = "/relatorio")
public class RelatorioController {

    private static final Logger LOG = LoggerFactory.getLogger(RelatorioController.class);

    /**
     * Tempo em que o relatório fica no estado Finalizado antes da publicação automática:
     * transição after(30 s) / publicar() do Diagrama de Estados. Nesse intervalo a psicopedagoga
     * pode usar reabrirParaCorrecao. Fica abaixo da restrição {d < 1 min} do Diagrama de Tempo (RNF04).
     */
    static final int SEGUNDOS_PARA_PUBLICAR = 30;

    /** Momento em que cada relatório entrou no estado Finalizado. */
    private final Map<Integer, LocalDateTime> finalizadosEm = new ConcurrentHashMap<>();

    private final RelatorioDAO relatorioDAO;
    private final SessaoDAO sessaoDAO;
    private final SessaoJogoDAO sessaoJogoDAO;
    private final ResponsavelDAO responsavelDAO;
    private final NotificacaoDAO notificacaoDAO;
    private final NotificacaoService notificacaoService;

    public RelatorioController(RelatorioDAO relatorioDAO, SessaoDAO sessaoDAO, SessaoJogoDAO sessaoJogoDAO,
                               ResponsavelDAO responsavelDAO, NotificacaoDAO notificacaoDAO,
                               NotificacaoService notificacaoService) {
        this.relatorioDAO = relatorioDAO;
        this.sessaoDAO = sessaoDAO;
        this.sessaoJogoDAO = sessaoJogoDAO;
        this.responsavelDAO = responsavelDAO;
        this.notificacaoDAO = notificacaoDAO;
        this.notificacaoService = notificacaoService;
    }

    /** Lista de relatórios da psicopedagoga. */
    @GetMapping("/relatorio")
    public String listarRelatorios(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("relatorios", relatorioDAO.listarPorPsicopedagoga(Acesso.usuarioId(sessao)));
        return "visao/tela-relatorio-lista";
    }

    /** Mensagem 1 (UC14): abrirModeloRelatorio(idSessao) -> retorno modeloDeRelatorio. */
    @GetMapping("/relatorio/sessao/{idSessao}")
    public String abrirModeloRelatorio(@PathVariable("idSessao") int idSessao, Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        RelatorioEvolucao relatorio = relatorioDAO.buscarPorSessao(idSessao);
        if (relatorio == null || relatorio.getSessao().getPsicopedagoga().getId() != Acesso.usuarioId(sessao)) {
            return "redirect:/sessao";
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("relatorio", relatorio);
        model.addAttribute("modeloDeRelatorio", relatorio.getModelo());
        model.addAttribute("segundosParaPublicar", segundosParaPublicar(relatorio));
        model.addAttribute("valores", relatorio.getValores());
        model.addAttribute("jogosAplicados", sessaoJogoDAO.listarPorSessao(idSessao));
        return "visao/tela-relatorio";
    }

    /**
     * Mensagem 2 (UC15 estende UC14), dentro do loop [relatório incompleto]:
     * salvarRascunho(id, dados) -> retorno rascunhoSalvo.
     */
    @PostMapping("/relatorio/{id}/rascunho")
    public String salvarRascunho(@PathVariable("id") int id, @RequestParam Map<String, String> dados,
                                 HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        RelatorioEvolucao relatorio = relatorioDAO.buscarPorId(id);
        if (relatorio == null) {
            return "redirect:/relatorio";
        }
        try {
            verificarAutoria(relatorio, sessao);
            relatorio.preencherCampos(valoresDoFormulario(relatorio, dados)); // 2.1
            relatorio.salvarRascunho();                                       // 2.2
            relatorioDAO.atualizar(relatorio);
            ra.addFlashAttribute("sucesso", "Rascunho salvo.");               // retorno rascunhoSalvo
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/relatorio/sessao/" + relatorio.getSessao().getId();
    }

    /**
     * Mensagem 3 (UC19 inclui UC21): finalizarRelatorio(id, dados) -> retorno confirmacaoDeFinalizacao.
     * Decisão "Relatório completo?" do Diagrama de Atividades: se faltar algum campo, o relatório
     * é salvo como rascunho e volta para revisão (o loop [relatório incompleto] continua).
     */
    @PostMapping("/relatorio/{id}/finalizar")
    public String finalizarRelatorio(@PathVariable("id") int id, @RequestParam Map<String, String> dados,
                                     HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        RelatorioEvolucao relatorio = relatorioDAO.buscarPorId(id);
        if (relatorio == null) {
            return "redirect:/relatorio";
        }
        int idSessao = relatorio.getSessao().getId();
        try {
            verificarAutoria(relatorio, sessao);
            relatorio.preencherCampos(valoresDoFormulario(relatorio, dados)); // 3.1
            if (!relatorio.isCompleto()) {                                    // [relatório incompleto]
                relatorio.salvarRascunho();
                relatorioDAO.atualizar(relatorio);
                ra.addFlashAttribute("erro", "Relatório incompleto: foi salvo como rascunho. Revise e preencha todos os campos.");
                return "redirect:/relatorio/sessao/" + idSessao;
            }
            relatorio.finalizar();                                            // 3.2
            armazenarNoHistorico(relatorio);                                  // 3.3
            ra.addFlashAttribute("sucesso", "Relatório finalizado. Ele será publicado automaticamente ao responsável em até "
                    + SEGUNDOS_PARA_PUBLICAR + " segundos. Se precisar corrigir, clique em \"Reabrir para correção\".");
            return "redirect:/relatorio/sessao/" + idSessao;                  // retorno confirmacaoDeFinalizacao
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            return "redirect:/relatorio/sessao/" + idSessao;
        }
    }

    /** Mensagem 3.3 - estado Finalizado: entry / armazenarNoHistorico(). */
    private void armazenarNoHistorico(RelatorioEvolucao relatorio) {
        relatorioDAO.atualizar(relatorio);
        finalizadosEm.put(relatorio.getId(), LocalDateTime.now());
        LOG.info("[auditoria] relatório #{} finalizado e armazenado no histórico", relatorio.getId());
    }

    /**
     * Mensagem 4 - «servicoAutomatico» publicarAutomaticamente(): transição after(30 s) / publicar()
     * (Finalizado -> Disponível) do Diagrama de Estados. O agendador verifica a cada 5 segundos os
     * relatórios finalizados e publica os que já passaram do intervalo de correção:
     * 4.1 relatorio.publicar() e 4.2 notificacaoService.enviarNotificacao(notificacao).
     */
    @Scheduled(fixedDelay = 5000, initialDelay = 5000)
    @ServicoAutomatico(gatilho = "relatório finalizado", tempoMaximoSeg = 60)
    public void publicarAutomaticamente() {
        LocalDateTime limite = LocalDateTime.now().minusSeconds(SEGUNDOS_PARA_PUBLICAR);
        for (RelatorioEvolucao relatorio : relatorioDAO.listarPorStatus(StatusRelatorio.FINALIZADO)) {
            // Finalizado antes de o sistema reiniciar: publica na primeira verificação.
            LocalDateTime finalizadoEm = finalizadosEm.getOrDefault(relatorio.getId(), limite);
            if (finalizadoEm.isAfter(limite)) {
                continue; // ainda dentro dos 30 s: pode ser reaberto para correção
            }
            try {
                relatorio.publicar();                                         // 4.1 Finalizado -> Disponível
                relatorioDAO.atualizar(relatorio);
                LOG.info("[auditoria] relatório #{} publicado", relatorio.getId());
                // Estado Disponível: entry / enviarNotificacao()
                Responsavel responsavel = relatorio.getSessao().getAgendamento().getCrianca().getResponsavel();
                Responsavel completo = responsavelDAO.buscarPorId(responsavel.getId());
                for (Notificacao notificacao : responsavel.getNotificacoes()) {
                    if (notificacao.getId() == 0) {
                        notificacao.setResponsavel(completo);
                        notificacaoService.enviarNotificacao(notificacao);    // 4.2 (4.2.1 assíncrona ao Responsável)
                        notificacaoDAO.inserir(notificacao);
                    }
                }
                finalizadosEm.remove(relatorio.getId());
            } catch (RuntimeException e) {
                LOG.error("Falha ao publicar o relatório #{}", relatorio.getId(), e);
            }
        }
    }

    /** Segundos que faltam para a publicação automática de um relatório finalizado. */
    int segundosParaPublicar(RelatorioEvolucao relatorio) {
        LocalDateTime finalizadoEm = finalizadosEm.get(relatorio.getId());
        if (finalizadoEm == null) {
            return 0;
        }
        long passados = Duration.between(finalizadoEm, LocalDateTime.now()).getSeconds();
        return (int) Math.max(0, SEGUNDOS_PARA_PUBLICAR - passados);
    }

    /** Transição reabrirParaCorrecao (Finalizado -> Em Elaboração), antes da publicação automática. */
    @PostMapping("/relatorio/{id}/reabrir")
    public String reabrirParaCorrecao(@PathVariable("id") int id, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        RelatorioEvolucao relatorio = relatorioDAO.buscarPorId(id);
        if (relatorio == null) {
            return "redirect:/relatorio";
        }
        try {
            verificarAutoria(relatorio, sessao);
            relatorio.reabrirParaCorrecao();
            relatorioDAO.atualizar(relatorio);
            finalizadosEm.remove(relatorio.getId());
            LOG.info("[auditoria] relatório #{} reaberto para correção", relatorio.getId());
            ra.addFlashAttribute("sucesso", "Relatório reaberto para correção. Ele volta a ficar Em Elaboração.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/relatorio/sessao/" + relatorio.getSessao().getId();
    }

    /**
     * opt [responsável acessa o relatório] - Mensagem 5 (UC16): acessarRelatorio(id) -> retorno dadosDoRelatorio,
     * com 5.1 relatorio.registrarVisualizacao() e 5.2 registrarAcessoNoHistorico(relatorio).
     * A psicopedagoga e a secretaria também podem consultar o relatório, sem mudar o estado.
     */
    @GetMapping("/relatorio/{id}")
    public String acessarRelatorio(@PathVariable("id") int id, Model model, HttpSession sessao, RedirectAttributes ra) {
        RelatorioEvolucao relatorio = relatorioDAO.buscarPorId(id);
        if (relatorio == null) {
            return "redirect:/";
        }
        if (Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            try {
                Responsavel titular = relatorio.getSessao().getAgendamento().getCrianca().getResponsavel();
                if (titular == null || titular.getId() != Acesso.usuarioId(sessao)) {
                    throw new IllegalStateException("Este registro pertence a outro responsável.");
                }
                StatusRelatorio antes = relatorio.getStatus();
                relatorio.registrarVisualizacao();                            // 5.1 Disponível -> Visualizado
                if (antes != relatorio.getStatus()) {
                    registrarAcessoNoHistorico(relatorio);                    // 5.2
                }
            } catch (RuntimeException e) {
                ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
                return "redirect:/portal";
            }
        } else if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("dadosDoRelatorio", relatorio);                    // retorno dadosDoRelatorio
        model.addAttribute("valores", relatorio.getValores());
        model.addAttribute("jogosAplicados", sessaoJogoDAO.listarPorSessao(relatorio.getSessao().getId()));
        return "visao/tela-relatorio-visualizar";
    }

    /** Mensagem 5.2 - estado Visualizado: entry / registrarAcessoNoHistorico(). */
    private void registrarAcessoNoHistorico(RelatorioEvolucao relatorio) {
        relatorioDAO.atualizar(relatorio);
        LOG.info("[auditoria] relatório #{} visualizado pelo responsável", relatorio.getId());
    }

    /** UC17 Consultar histórico de atendimentos (Responsável). */
    @GetMapping("/relatorio/historico")
    public String consultarHistorico(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            return Acesso.REDIRECT_LOGIN;
        }
        int id = Acesso.usuarioId(sessao);
        List<Sessao> sessoes = sessaoDAO.listarEncerradasPorResponsavel(id);
        Map<Integer, RelatorioEvolucao> relatorios = new HashMap<>();
        Map<Integer, Object> jogos = new HashMap<>();
        for (Sessao s : sessoes) {
            relatorios.put(s.getId(), relatorioDAO.buscarPorSessao(s.getId()));
            jogos.put(s.getId(), sessaoJogoDAO.listarPorSessao(s.getId()));
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("sessoes", sessoes);
        model.addAttribute("relatorios", relatorios);
        model.addAttribute("jogos", jogos);
        return "visao/portal-historico";
    }

    /** Somente a psicopedagoga que conduziu a sessão pode alterar o relatório. */
    private void verificarAutoria(RelatorioEvolucao relatorio, HttpSession sessao) {
        if (relatorio.getSessao().getPsicopedagoga() == null
                || relatorio.getSessao().getPsicopedagoga().getId() != Acesso.usuarioId(sessao)) {
            throw new IllegalStateException("Somente a psicopedagoga que conduziu a sessão pode alterar este relatório.");
        }
    }

    /** Os campos do formulário chegam como campo0, campo1... na ordem do modelo padrão. */
    private Map<String, String> valoresDoFormulario(RelatorioEvolucao relatorio, Map<String, String> dados) {
        Map<String, String> valores = new LinkedHashMap<>();
        List<String> campos = relatorio.getModelo().getListaCampos();
        for (int i = 0; i < campos.size(); i++) {
            valores.put(campos.get(i), dados.getOrDefault("campo" + i, ""));
        }
        return valores;
    }
}
