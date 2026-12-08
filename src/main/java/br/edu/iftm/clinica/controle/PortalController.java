package br.edu.iftm.clinica.controle;

import br.edu.iftm.clinica.modelo.Notificacao;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.perfil.Controlador;
import br.edu.iftm.clinica.persistencia.AgendamentoDAO;
import br.edu.iftm.clinica.persistencia.ContratoDAO;
import br.edu.iftm.clinica.persistencia.CriancaDAO;
import br.edu.iftm.clinica.persistencia.NotificacaoDAO;
import br.edu.iftm.clinica.persistencia.PagamentoDAO;
import br.edu.iftm.clinica.persistencia.RelatorioDAO;
import br.edu.iftm.clinica.persistencia.ResponsavelDAO;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * «controlador» PortalController - tela «boundary» PortalResponsavel.
 * Reúne para o responsável: crianças, agendamentos, contratos (UC06), cobranças (UC08),
 * relatórios (UC16) e notificações (UC21).
 */
@Controller
@Controlador(rotaBase = "/portal")
public class PortalController {

    private final ResponsavelDAO responsavelDAO;
    private final CriancaDAO criancaDAO;
    private final AgendamentoDAO agendamentoDAO;
    private final ContratoDAO contratoDAO;
    private final PagamentoDAO pagamentoDAO;
    private final RelatorioDAO relatorioDAO;
    private final NotificacaoDAO notificacaoDAO;

    public PortalController(ResponsavelDAO responsavelDAO, CriancaDAO criancaDAO, AgendamentoDAO agendamentoDAO,
                            ContratoDAO contratoDAO, PagamentoDAO pagamentoDAO, RelatorioDAO relatorioDAO,
                            NotificacaoDAO notificacaoDAO) {
        this.responsavelDAO = responsavelDAO;
        this.criancaDAO = criancaDAO;
        this.agendamentoDAO = agendamentoDAO;
        this.contratoDAO = contratoDAO;
        this.pagamentoDAO = pagamentoDAO;
        this.relatorioDAO = relatorioDAO;
        this.notificacaoDAO = notificacaoDAO;
    }

    @GetMapping("/portal")
    public String portal(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            return Acesso.REDIRECT_LOGIN;
        }
        int id = Acesso.usuarioId(sessao);
        Responsavel responsavel = responsavelDAO.buscarPorId(id);
        Acesso.preparar(model, sessao);
        model.addAttribute("responsavel", responsavel);
        model.addAttribute("criancas", criancaDAO.listarPorResponsavel(id));
        model.addAttribute("agendamentos", agendamentoDAO.listarPorResponsavel(id));
        model.addAttribute("contratos", contratoDAO.listarPorResponsavel(id));
        model.addAttribute("pagamentos", pagamentoDAO.listarPorResponsavel(id));
        model.addAttribute("relatorios", relatorioDAO.listarPorResponsavel(id));
        model.addAttribute("notificacoes", notificacaoDAO.listarPorResponsavel(id));
        return "visao/portal-responsavel";
    }

    @PostMapping("/portal/notificacoes/{id}/lida")
    public String marcarComoLida(@PathVariable("id") int idNotificacao, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Notificacao n = notificacaoDAO.buscarPorId(idNotificacao);
        if (n != null && n.getResponsavel().getId() == Acesso.usuarioId(sessao)) {
            n.setLida(true);
            notificacaoDAO.atualizar(n);
        }
        return "redirect:/portal#notificacoes";
    }
}
