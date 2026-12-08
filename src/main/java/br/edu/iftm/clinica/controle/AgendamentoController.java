package br.edu.iftm.clinica.controle;

import br.edu.iftm.clinica.modelo.Agendamento;
import br.edu.iftm.clinica.modelo.Crianca;
import br.edu.iftm.clinica.modelo.Notificacao;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.modelo.Secretaria;
import br.edu.iftm.clinica.perfil.Controlador;
import br.edu.iftm.clinica.persistencia.AgendamentoDAO;
import br.edu.iftm.clinica.persistencia.CriancaDAO;
import br.edu.iftm.clinica.persistencia.FuncionarioDAO;
import br.edu.iftm.clinica.persistencia.NotificacaoDAO;
import br.edu.iftm.clinica.persistencia.PagamentoDAO;
import br.edu.iftm.clinica.persistencia.ResponsavelDAO;
import br.edu.iftm.clinica.servicos.NotificacaoService;
import jakarta.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * «controlador» AgendamentoController - Módulo de Agendamento (Diagrama de Componentes).
 * Telas «boundary» TelaAgendamento (secretaria) e PortalResponsavel (solicitação).
 *
 * Fluxo do Diagrama de Atividades TO-BE:
 * Solicitar atendimento pelo sistema (UC01) -> Consultar agenda no sistema -> [Há horário disponível?]
 *   [não] Propor novo horário (UC04) -> Consultar agenda no sistema
 *   [sim] Cadastrar criança e responsável (CadastroController)
 * ... [Pagamento confirmado?] [sim] Confirmar agendamento e notificar responsável (UC11 inclui UC21).
 */
@Controller
@Controlador(rotaBase = "/agendamento")
public class AgendamentoController {

    private static final Logger LOG = LoggerFactory.getLogger(AgendamentoController.class);
    private static final LocalTime ABERTURA = LocalTime.of(8, 0);
    private static final LocalTime ULTIMO_HORARIO = LocalTime.of(17, 10);

    private final AgendamentoDAO agendamentoDAO;
    private final CriancaDAO criancaDAO;
    private final ResponsavelDAO responsavelDAO;
    private final FuncionarioDAO funcionarioDAO;
    private final PagamentoDAO pagamentoDAO;
    private final NotificacaoDAO notificacaoDAO;
    private final NotificacaoService notificacaoService;

    public AgendamentoController(AgendamentoDAO agendamentoDAO, CriancaDAO criancaDAO, ResponsavelDAO responsavelDAO,
                                 FuncionarioDAO funcionarioDAO, PagamentoDAO pagamentoDAO, NotificacaoDAO notificacaoDAO,
                                 NotificacaoService notificacaoService) {
        this.agendamentoDAO = agendamentoDAO;
        this.criancaDAO = criancaDAO;
        this.responsavelDAO = responsavelDAO;
        this.funcionarioDAO = funcionarioDAO;
        this.pagamentoDAO = pagamentoDAO;
        this.notificacaoDAO = notificacaoDAO;
        this.notificacaoService = notificacaoService;
    }

    // ===================== UC01 Solicitar atendimento (Responsável) =====================

    @GetMapping("/agendamento/solicitar")
    public String telaSolicitar(Model model, HttpSession sessao) {
        Acesso.preparar(model, sessao);
        if (Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            model.addAttribute("criancas", criancaDAO.listarPorResponsavel(Acesso.usuarioId(sessao)));
        }
        return "visao/portal-solicitar";
    }

    @PostMapping("/agendamento/solicitar")
    public String solicitarAtendimento(@RequestParam Map<String, String> dados, HttpSession sessao, RedirectAttributes ra) {
        try {
            LocalDateTime dataHora = LocalDateTime.parse(obrigatorio(dados, "dataHora", "Escolha a data e o horário desejados."));
            Responsavel responsavel;
            if (Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
                responsavel = responsavelDAO.buscarPorId(Acesso.usuarioId(sessao));
            } else {
                responsavel = novoResponsavel(dados);
            }
            Crianca crianca = escolherCrianca(responsavel, dados);
            responsavel.solicitarAtendimento(crianca, dataHora);
            if (responsavel.getId() == 0) {
                responsavelDAO.inserir(responsavel);
                Acesso.entrar(sessao, responsavel.getId(), responsavel.getNome(), Acesso.RESPONSAVEL);
            }
            if (crianca.getId() == 0) {
                criancaDAO.inserir(crianca);
            }
            Agendamento solicitado = crianca.getAgendamentos().get(crianca.getAgendamentos().size() - 1);
            agendamentoDAO.inserir(solicitado);
            LOG.info("[auditoria] atendimento solicitado #{} pelo responsável #{}", solicitado.getId(), responsavel.getId());
            ra.addFlashAttribute("sucesso", "Solicitação enviada! A secretaria vai consultar a agenda e você acompanha tudo por aqui.");
            return "redirect:/portal";
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", mensagem(e));
            return "redirect:/agendamento/solicitar";
        }
    }

    private Responsavel novoResponsavel(Map<String, String> dados) {
        String login = obrigatorio(dados, "login", "Escolha um login.");
        if (responsavelDAO.buscarPorLogin(login) != null || funcionarioDAO.buscarPorLogin(login) != null) {
            throw new IllegalArgumentException("Este login já está em uso. Escolha outro.");
        }
        String senha = obrigatorio(dados, "senha", "Escolha uma senha.");
        if (senha.length() < 6) {
            throw new IllegalArgumentException("A senha precisa ter pelo menos 6 caracteres.");
        }
        Responsavel r = new Responsavel();
        r.setNome(obrigatorio(dados, "nome", "Informe seu nome."));
        r.setTelefone(dados.get("telefone"));
        r.setEmail(dados.get("email"));
        r.setLogin(login);
        r.setSenha(BCrypt.hashpw(senha, BCrypt.gensalt(10)));
        return r;
    }

    private Crianca escolherCrianca(Responsavel responsavel, Map<String, String> dados) {
        String idCrianca = dados.getOrDefault("idCrianca", "0");
        if (!idCrianca.isBlank() && !"0".equals(idCrianca)) {
            Crianca existente = criancaDAO.buscarPorId(Integer.parseInt(idCrianca));
            if (existente == null || existente.getResponsavel().getId() != responsavel.getId()) {
                throw new IllegalArgumentException("Criança não encontrada.");
            }
            return existente;
        }
        Crianca nova = new Crianca();
        nova.setNome(obrigatorio(dados, "nomeCrianca", "Informe o nome da criança."));
        String nascimento = dados.get("dataNascimento");
        if (nascimento != null && !nascimento.isBlank()) {
            nova.setDataNascimento(LocalDate.parse(nascimento));
        }
        nova.setResponsavel(responsavel);
        return nova;
    }

    // ===================== Consultar agenda no sistema (Secretaria) =====================

    @GetMapping("/agendamento")
    public String consultarAgenda(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        List<Agendamento> solicitacoes = new ArrayList<>(agendamentoDAO.listarPorStatus(Agendamento.SOLICITADO));
        solicitacoes.addAll(agendamentoDAO.listarPorStatus(Agendamento.HORARIO_PROPOSTO));
        Map<Integer, Boolean> disponivel = new HashMap<>();
        for (Agendamento a : solicitacoes) {
            disponivel.put(a.getId(), haHorarioDisponivel(a.getDataHora(), a.getId()));
        }
        List<Agendamento> agendados = agendamentoDAO.listarPorStatus(Agendamento.AGENDADO);
        Map<Integer, Boolean> pago = new HashMap<>();
        for (Agendamento a : agendados) {
            pago.put(a.getId(), pagamentoDAO.existeConfirmadoParaCrianca(a.getCrianca().getId()));
        }
        model.addAttribute("solicitacoes", solicitacoes);
        model.addAttribute("disponivel", disponivel);
        model.addAttribute("agendados", agendados);
        model.addAttribute("pagamentoConfirmado", pago);
        model.addAttribute("confirmados", agendamentoDAO.listarPorStatus(Agendamento.CONFIRMADO));
        model.addAttribute("criancas", criancaDAO.listar());
        return "visao/tela-agendamento";
    }

    /** Decisão "Há horário disponível?": dentro do horário da clínica e sem outra sessão no mesmo horário. */
    boolean haHorarioDisponivel(LocalDateTime dataHora, int idIgnorar) {
        if (dataHora.isBefore(LocalDateTime.now())) {
            return false;
        }
        DayOfWeek dia = dataHora.getDayOfWeek();
        if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
            return false;
        }
        LocalTime hora = dataHora.toLocalTime();
        if (hora.isBefore(ABERTURA) || hora.isAfter(ULTIMO_HORARIO)) {
            return false;
        }
        return !agendamentoDAO.existeConflito(dataHora, idIgnorar);
    }

    /** UC04 Propor novo horário -> volta para "Consultar agenda no sistema". */
    @PostMapping("/agendamento/{id}/propor-horario")
    public String proporNovoHorario(@PathVariable("id") int id, @RequestParam("novaDataHora") String novaDataHora,
                                    HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Agendamento a = agendamentoDAO.buscarPorId(id);
            a.remarcar(LocalDateTime.parse(novaDataHora));
            agendamentoDAO.atualizar(a);
            enviarNotificacoes(a.getCrianca().getResponsavel());
            LOG.info("[auditoria] novo horário proposto para o agendamento #{}", id);
            ra.addFlashAttribute("sucesso", "Novo horário proposto para " + a.getCrianca().getNome()
                    + " e responsável avisado. Consulte a agenda novamente.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", mensagem(e));
        }
        return "redirect:/agendamento";
    }

    /** UC03 Agendar sessão para uma criança já cadastrada. */
    @PostMapping("/agendamento/nova")
    public String agendarSessao(@RequestParam("idCrianca") int idCrianca, @RequestParam("dataHora") String dataHora,
                                HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            LocalDateTime quando = LocalDateTime.parse(dataHora);
            if (!haHorarioDisponivel(quando, 0)) {
                throw new IllegalStateException("Não há horário disponível nesse dia e horário. Escolha outro.");
            }
            Secretaria secretaria = (Secretaria) funcionarioDAO.buscarPorId(Acesso.usuarioId(sessao));
            Crianca crianca = criancaDAO.buscarPorId(idCrianca);
            Agendamento a = secretaria.agendarSessao(crianca, quando);
            agendamentoDAO.inserir(a);
            LOG.info("[auditoria] sessão agendada #{} para a criança #{}", a.getId(), idCrianca);
            ra.addFlashAttribute("sucesso", "Sessão agendada para " + crianca.getNome() + ".");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", mensagem(e));
        }
        return "redirect:/agendamento";
    }

    /** UC11 Confirmar agendamento e notificar responsável - somente com [Pagamento confirmado? sim]. */
    @PostMapping("/agendamento/{id}/confirmar")
    public String confirmarAgendamento(@PathVariable("id") int id, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Agendamento a = agendamentoDAO.buscarPorId(id);
            if (!pagamentoDAO.existeConfirmadoParaCrianca(a.getCrianca().getId())) {
                throw new IllegalStateException("O pagamento ainda não foi confirmado pelo financeiro.");
            }
            a.confirmar();
            agendamentoDAO.atualizar(a);
            enviarNotificacoes(a.getCrianca().getResponsavel());
            LOG.info("[auditoria] agendamento #{} confirmado", id);
            ra.addFlashAttribute("sucesso", "Agendamento confirmado e responsável notificado.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", mensagem(e));
        }
        return "redirect:/agendamento";
    }

    @PostMapping("/agendamento/{id}/cancelar")
    public String cancelar(@PathVariable("id") int id, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Agendamento a = agendamentoDAO.buscarPorId(id);
            a.cancelar();
            agendamentoDAO.atualizar(a);
            LOG.info("[auditoria] agendamento #{} cancelado", id);
            ra.addFlashAttribute("sucesso", "Agendamento cancelado.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", mensagem(e));
        }
        return "redirect:/agendamento";
    }

    /** UC21 Notificar responsável: envia e grava as notificações geradas pelo modelo. */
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

    static String obrigatorio(Map<String, String> dados, String campo, String mensagem) {
        String valor = dados.get(campo);
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor.trim();
    }

    static String mensagem(RuntimeException e) {
        if (e instanceof java.time.format.DateTimeParseException) {
            return "Informe uma data e horário válidos.";
        }
        if (e instanceof NullPointerException || e instanceof ClassCastException) {
            return "Registro não encontrado ou sem permissão para esta operação.";
        }
        return e.getMessage() == null ? "Não foi possível concluir a operação." : e.getMessage();
    }
}
