package br.edu.iftm.clinica.controle;

import br.edu.iftm.clinica.modelo.Contrato;
import br.edu.iftm.clinica.modelo.Financeiro;
import br.edu.iftm.clinica.modelo.Notificacao;
import br.edu.iftm.clinica.modelo.Pagamento;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.perfil.Controlador;
import br.edu.iftm.clinica.persistencia.ContratoDAO;
import br.edu.iftm.clinica.persistencia.FuncionarioDAO;
import br.edu.iftm.clinica.persistencia.NotificacaoDAO;
import br.edu.iftm.clinica.persistencia.PagamentoDAO;
import br.edu.iftm.clinica.persistencia.ResponsavelDAO;
import br.edu.iftm.clinica.servicos.GatewayPagamentoService;
import br.edu.iftm.clinica.servicos.NotificacaoService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * «controlador» PagamentoController - Módulo Financeiro (Diagrama de Componentes).
 * Tela «boundary» TelaFinanceiro (financeiro) e PortalResponsavel (pagamento online).
 *
 * Fluxo do Diagrama de Atividades TO-BE:
 * Gerar cobrança no sistema (UC07) -> Efetuar pagamento online (UC08) -> Validar pagamento no sistema (UC09)
 * -> [Pagamento confirmado?] [não] Enviar lembrete de cobrança (UC10) -> Efetuar pagamento online.
 */
@Controller
@Controlador(rotaBase = "/pagamento")
public class PagamentoController {

    private static final Logger LOG = LoggerFactory.getLogger(PagamentoController.class);

    private final PagamentoDAO pagamentoDAO;
    private final ContratoDAO contratoDAO;
    private final FuncionarioDAO funcionarioDAO;
    private final ResponsavelDAO responsavelDAO;
    private final NotificacaoDAO notificacaoDAO;
    private final GatewayPagamentoService gatewayPagamentoService;
    private final NotificacaoService notificacaoService;

    public PagamentoController(PagamentoDAO pagamentoDAO, ContratoDAO contratoDAO, FuncionarioDAO funcionarioDAO,
                               ResponsavelDAO responsavelDAO, NotificacaoDAO notificacaoDAO,
                               GatewayPagamentoService gatewayPagamentoService, NotificacaoService notificacaoService) {
        this.pagamentoDAO = pagamentoDAO;
        this.contratoDAO = contratoDAO;
        this.funcionarioDAO = funcionarioDAO;
        this.responsavelDAO = responsavelDAO;
        this.notificacaoDAO = notificacaoDAO;
        this.gatewayPagamentoService = gatewayPagamentoService;
        this.notificacaoService = notificacaoService;
    }

    @GetMapping("/pagamento")
    public String telaFinanceiro(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.FINANCEIRO)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        List<Contrato> ativos = contratoDAO.listarPorStatus(Contrato.ATIVO);
        Map<Integer, Pagamento> ultimaCobranca = new HashMap<>();
        for (Contrato c : ativos) {
            List<Pagamento> cobrancas = pagamentoDAO.listarPorContrato(c.getId());
            if (!cobrancas.isEmpty()) {
                ultimaCobranca.put(c.getId(), cobrancas.get(0));
            }
        }
        List<Pagamento> paraValidar = new ArrayList<>(pagamentoDAO.listarPorStatus(Pagamento.PAGO));
        paraValidar.addAll(pagamentoDAO.listarPorStatus(Pagamento.NAO_CONFIRMADO));
        model.addAttribute("contratos", ativos);
        model.addAttribute("ultimaCobranca", ultimaCobranca);
        model.addAttribute("paraValidar", paraValidar);
        model.addAttribute("pendentes", pagamentoDAO.listarPorStatus(Pagamento.PENDENTE));
        model.addAttribute("vencimentoSugerido", LocalDate.now().plusDays(7));
        return "visao/tela-financeiro";
    }

    /** UC07 Gerar cobrança. */
    @PostMapping("/pagamento/cobranca")
    public String gerarCobranca(@RequestParam("idContrato") int idContrato, @RequestParam("dataVencimento") String dataVencimento,
                                HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.FINANCEIRO)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Financeiro financeiro = (Financeiro) funcionarioDAO.buscarPorId(Acesso.usuarioId(sessao));
            Contrato contrato = contratoDAO.buscarPorId(idContrato);
            Pagamento p = financeiro.gerarCobranca(contrato, LocalDate.parse(dataVencimento));
            pagamentoDAO.inserir(p);
            LOG.info("[auditoria] cobrança #{} gerada para o contrato #{}", p.getId(), idContrato);
            ra.addFlashAttribute("sucesso", "Cobrança gerada para " + contrato.getCrianca().getNome() + ".");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/pagamento";
    }

    /** UC09 Validar pagamento -> [Pagamento confirmado?] [não] UC10 Enviar lembrete de cobrança. */
    @PostMapping("/pagamento/{id}/validar")
    public String validarPagamento(@PathVariable("id") int id, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.FINANCEIRO)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Financeiro financeiro = (Financeiro) funcionarioDAO.buscarPorId(Acesso.usuarioId(sessao));
            Pagamento p = pagamentoDAO.buscarPorId(id);
            if (financeiro.validarPagamento(p)) {
                pagamentoDAO.atualizar(p);
                LOG.info("[auditoria] pagamento #{} validado pelo financeiro #{}", id, financeiro.getId());
                ra.addFlashAttribute("sucesso", "Pagamento confirmado. A secretaria já pode confirmar o agendamento.");
            } else {
                financeiro.enviarLembrete(p);
                pagamentoDAO.atualizar(p);
                enviarNotificacoes(p.getContrato().getResponsavel());
                LOG.info("[auditoria] pagamento #{} não confirmado: lembrete enviado", id);
                ra.addFlashAttribute("erro", "Pagamento não confirmado. Um lembrete de cobrança foi enviado ao responsável.");
            }
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/pagamento";
    }

    /** UC18 Emitir relatório financeiro. */
    @GetMapping("/pagamento/relatorio")
    public String emitirRelatorioFinanceiro(@RequestParam(value = "inicio", required = false) String inicio,
                                            @RequestParam(value = "fim", required = false) String fim,
                                            Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.FINANCEIRO)) {
            return Acesso.REDIRECT_LOGIN;
        }
        LocalDate dataInicio;
        LocalDate dataFim;
        try {
            dataInicio = inicio == null || inicio.isBlank() ? LocalDate.now().withDayOfMonth(1) : LocalDate.parse(inicio);
            dataFim = fim == null || fim.isBlank() ? dataInicio.plusMonths(1).minusDays(1) : LocalDate.parse(fim);
        } catch (java.time.format.DateTimeParseException e) {
            model.addAttribute("erro", "Informe datas válidas para o período.");
            dataInicio = LocalDate.now().withDayOfMonth(1);
            dataFim = dataInicio.plusMonths(1).minusDays(1);
        }
        if (dataFim.isBefore(dataInicio)) {
            model.addAttribute("erro", "A data final deve ser depois da data inicial.");
            LocalDate troca = dataInicio;
            dataInicio = dataFim;
            dataFim = troca;
        }
        List<Pagamento> pagamentos = pagamentoDAO.listarPorPeriodo(dataInicio, dataFim);
        Map<String, Double> totais = new LinkedHashMap<>();
        totais.put(Pagamento.CONFIRMADO, 0.0);
        totais.put(Pagamento.PAGO, 0.0);
        totais.put(Pagamento.PENDENTE, 0.0);
        totais.put(Pagamento.NAO_CONFIRMADO, 0.0);
        double total = 0;
        for (Pagamento p : pagamentos) {
            totais.merge(p.getStatus(), p.getValor(), Double::sum);
            total += p.getValor();
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("inicio", dataInicio);
        model.addAttribute("fim", dataFim);
        model.addAttribute("pagamentos", pagamentos);
        model.addAttribute("totais", totais);
        model.addAttribute("total", total);
        return "visao/tela-financeiro-relatorio";
    }

    // ===================== UC08 Efetuar pagamento online (Responsável) =====================

    @GetMapping("/pagamento/{id}/pagar")
    public String telaPagamento(@PathVariable("id") int id, Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Pagamento p = pagamentoDAO.buscarPorId(id);
        if (p == null || p.getContrato().getResponsavel().getId() != Acesso.usuarioId(sessao)) {
            return "redirect:/portal";
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("pagamento", p);
        return "visao/portal-pagamento";
    }

    @PostMapping("/pagamento/{id}/pagar")
    public String efetuarPagamento(@PathVariable("id") int id, @RequestParam("formaPagamento") String formaPagamento,
                                   @RequestParam(value = "numeroCartao", required = false) String numeroCartao,
                                   HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Responsavel responsavel = responsavelDAO.buscarPorId(Acesso.usuarioId(sessao));
            Pagamento p = pagamentoDAO.buscarPorId(id);
            responsavel.efetuarPagamento(p, formaPagamento);
            boolean aprovado = gatewayPagamentoService.processarPagamento(p, numeroCartao);
            pagamentoDAO.atualizar(p);
            LOG.info("[auditoria] pagamento online da cobrança #{} ({})", id, formaPagamento);
            if (aprovado) {
                ra.addFlashAttribute("sucesso", "Pagamento enviado! Agora o financeiro vai validar.");
            } else {
                ra.addFlashAttribute("erro", "O pagamento ainda não foi aprovado pelo gateway. O financeiro vai verificar.");
            }
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            Pagamento p = pagamentoDAO.buscarPorId(id);
            boolean titular = p != null && p.getContrato().getResponsavel().getId() == Acesso.usuarioId(sessao)
                    && Pagamento.PENDENTE.equals(p.getStatus());
            return titular ? "redirect:/pagamento/" + id + "/pagar" : "redirect:/portal#pagamentos";
        }
        return "redirect:/portal#pagamentos";
    }

    private void enviarNotificacoes(Responsavel responsavel) {
        Responsavel completo = responsavelDAO.buscarPorId(responsavel.getId());
        for (Notificacao n : responsavel.getNotificacoes()) {
            if (n.getId() == 0) {
                n.setResponsavel(completo);
                notificacaoService.enviarNotificacao(n);
                notificacaoDAO.inserir(n);
            }
        }
    }
}
