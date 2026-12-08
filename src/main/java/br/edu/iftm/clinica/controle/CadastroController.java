package br.edu.iftm.clinica.controle;

import br.edu.iftm.clinica.modelo.Agendamento;
import br.edu.iftm.clinica.modelo.Contrato;
import br.edu.iftm.clinica.modelo.Crianca;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.modelo.Secretaria;
import br.edu.iftm.clinica.perfil.Controlador;
import br.edu.iftm.clinica.persistencia.AgendamentoDAO;
import br.edu.iftm.clinica.persistencia.ContratoDAO;
import br.edu.iftm.clinica.persistencia.CriancaDAO;
import br.edu.iftm.clinica.persistencia.FuncionarioDAO;
import br.edu.iftm.clinica.persistencia.PagamentoDAO;
import br.edu.iftm.clinica.persistencia.ResponsavelDAO;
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
import java.util.Map;

/**
 * «controlador» CadastroController - Módulo de Cadastro (Diagrama de Componentes).
 * Tela «boundary» TelaCadastro.
 * UC02 Manter cadastro de criança e responsável, UC05 Gerar contrato digital, UC06 Aceitar contrato digital.
 */
@Controller
@Controlador(rotaBase = "/cadastro")
public class CadastroController {

    private static final Logger LOG = LoggerFactory.getLogger(CadastroController.class);

    private final CriancaDAO criancaDAO;
    private final ResponsavelDAO responsavelDAO;
    private final AgendamentoDAO agendamentoDAO;
    private final ContratoDAO contratoDAO;
    private final PagamentoDAO pagamentoDAO;
    private final FuncionarioDAO funcionarioDAO;
    private final AgendamentoController agendamentoController;

    public CadastroController(CriancaDAO criancaDAO, ResponsavelDAO responsavelDAO, AgendamentoDAO agendamentoDAO,
                              ContratoDAO contratoDAO, PagamentoDAO pagamentoDAO, FuncionarioDAO funcionarioDAO,
                              AgendamentoController agendamentoController) {
        this.criancaDAO = criancaDAO;
        this.responsavelDAO = responsavelDAO;
        this.agendamentoDAO = agendamentoDAO;
        this.contratoDAO = contratoDAO;
        this.pagamentoDAO = pagamentoDAO;
        this.funcionarioDAO = funcionarioDAO;
        this.agendamentoController = agendamentoController;
    }

    /** UC02 - lista de crianças e responsáveis e contratos emitidos. */
    @GetMapping("/cadastro")
    public String telaCadastro(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("criancas", criancaDAO.listar());
        model.addAttribute("responsaveis", responsavelDAO.listar());
        model.addAttribute("contratos", contratoDAO.listar());
        return "visao/tela-cadastro";
    }

    // ===================== [Há horário disponível? sim] Cadastrar criança e responsável =====================

    @GetMapping("/cadastro/agendamento/{id}")
    public String telaCadastrarCriancaEResponsavel(@PathVariable("id") int idAgendamento, Model model,
                                                   HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Agendamento a = agendamentoDAO.buscarPorId(idAgendamento);
        if (a == null) {
            ra.addFlashAttribute("erro", "Solicitação não encontrada.");
            return "redirect:/agendamento";
        }
        if (!agendamentoController.haHorarioDisponivel(a.getDataHora(), a.getId())) {
            ra.addFlashAttribute("erro", "Não há horário disponível para esta solicitação. Proponha um novo horário.");
            return "redirect:/agendamento";
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("agendamento", a);
        model.addAttribute("crianca", criancaDAO.buscarPorId(a.getCrianca().getId()));
        model.addAttribute("responsavel", responsavelDAO.buscarPorId(a.getCrianca().getResponsavel().getId()));
        return "visao/tela-cadastro-agendamento";
    }

    @PostMapping("/cadastro/agendamento/{id}")
    public String cadastrarCriancaEResponsavel(@PathVariable("id") int idAgendamento, @RequestParam Map<String, String> dados,
                                               HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Agendamento a = agendamentoDAO.buscarPorId(idAgendamento);
            Responsavel r = responsavelDAO.buscarPorId(a.getCrianca().getResponsavel().getId());
            preencherResponsavel(r, dados);
            Crianca c = criancaDAO.buscarPorId(a.getCrianca().getId());
            preencherCrianca(c, dados);
            responsavelDAO.atualizar(r);
            criancaDAO.atualizar(c);
            Secretaria secretaria = (Secretaria) funcionarioDAO.buscarPorId(Acesso.usuarioId(sessao));
            secretaria.agendarSessao(a);
            agendamentoDAO.atualizar(a);
            LOG.info("[auditoria] cadastro completado e agendamento #{} registrado", idAgendamento);
            ra.addFlashAttribute("sucesso", "Cadastro salvo e sessão agendada. Agora gere o contrato digital.");
            return "redirect:/cadastro/contrato/novo?idCrianca=" + c.getId();
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            return "redirect:/cadastro/agendamento/" + idAgendamento;
        }
    }

    // ===================== UC02 Manter cadastro (incluir, alterar, excluir) =====================

    @GetMapping("/cadastro/crianca/nova")
    public String telaNovaCrianca(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("crianca", new Crianca());
        model.addAttribute("responsaveis", responsavelDAO.listar());
        return "visao/tela-crianca";
    }

    @PostMapping("/cadastro/crianca/nova")
    public String cadastrarCrianca(@RequestParam Map<String, String> dados, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Responsavel r = responsavelDAO.buscarPorId(Integer.parseInt(dados.getOrDefault("idResponsavel", "0")));
            if (r == null) {
                throw new IllegalArgumentException("Escolha o responsável.");
            }
            Secretaria secretaria = (Secretaria) funcionarioDAO.buscarPorId(Acesso.usuarioId(sessao));
            Crianca c = secretaria.cadastrarCrianca(r, dados.get("nome"), data(dados.get("dataNascimento")),
                    dados.get("diagnostico"), dados.get("observacoes"));
            criancaDAO.inserir(c);
            LOG.info("[auditoria] criança #{} cadastrada", c.getId());
            ra.addFlashAttribute("sucesso", "Criança cadastrada.");
            return "redirect:/cadastro";
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            return "redirect:/cadastro/crianca/nova";
        }
    }

    @GetMapping("/cadastro/crianca/{id}")
    public String telaEditarCrianca(@PathVariable("id") int id, Model model, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Crianca c = criancaDAO.buscarPorId(id);
        if (c == null) {
            ra.addFlashAttribute("erro", "Cadastro não encontrado.");
            return "redirect:/cadastro";
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("crianca", c);
        model.addAttribute("responsavel", responsavelDAO.buscarPorId(c.getResponsavel().getId()));
        model.addAttribute("responsaveis", responsavelDAO.listar());
        return "visao/tela-crianca";
    }

    @PostMapping("/cadastro/crianca/{id}")
    public String alterarCrianca(@PathVariable("id") int id, @RequestParam Map<String, String> dados,
                                 HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Crianca c = criancaDAO.buscarPorId(id);
            preencherCrianca(c, dados);
            criancaDAO.atualizar(c);
            Responsavel r = responsavelDAO.buscarPorId(c.getResponsavel().getId());
            preencherResponsavel(r, dados);
            responsavelDAO.atualizar(r);
            LOG.info("[auditoria] cadastro da criança #{} alterado", id);
            ra.addFlashAttribute("sucesso", "Cadastro atualizado.");
            return "redirect:/cadastro";
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            return "redirect:/cadastro/crianca/" + id;
        }
    }

    @PostMapping("/cadastro/crianca/{id}/excluir")
    public String excluirCrianca(@PathVariable("id") int id, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            criancaDAO.excluir(id);
            LOG.info("[auditoria] criança #{} excluída", id);
            ra.addFlashAttribute("sucesso", "Cadastro excluído.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/cadastro";
    }

    // ===================== UC05 Gerar contrato digital =====================

    @GetMapping("/cadastro/contrato/novo")
    public String telaGerarContrato(@RequestParam("idCrianca") int idCrianca, Model model, HttpSession sessao,
                                    RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Crianca c = criancaDAO.buscarPorId(idCrianca);
        if (c == null) {
            ra.addFlashAttribute("erro", "Cadastro não encontrado.");
            return "redirect:/cadastro";
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("crianca", c);
        model.addAttribute("responsavel", responsavelDAO.buscarPorId(c.getResponsavel().getId()));
        model.addAttribute("contratos", contratoDAO.listarPorCrianca(idCrianca));
        return "visao/tela-contrato-novo";
    }

    @PostMapping("/cadastro/contrato")
    public String gerarContrato(@RequestParam("idCrianca") int idCrianca, @RequestParam("valorMensal") String valorMensal,
                                HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.SECRETARIA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Crianca c = criancaDAO.buscarPorId(idCrianca);
            Responsavel r = responsavelDAO.buscarPorId(c.getResponsavel().getId());
            Secretaria secretaria = (Secretaria) funcionarioDAO.buscarPorId(Acesso.usuarioId(sessao));
            Contrato contrato = secretaria.gerarContrato(r, c, Double.parseDouble(valorMensal.replace(",", ".")));
            contratoDAO.inserir(contrato);
            LOG.info("[auditoria] contrato #{} gerado para a criança #{}", contrato.getId(), idCrianca);
            ra.addFlashAttribute("sucesso", "Contrato digital gerado. Ele aparece no portal do responsável para aceite.");
            return "redirect:/cadastro";
        } catch (NumberFormatException e) {
            ra.addFlashAttribute("erro", "Informe um valor mensal válido.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/cadastro/contrato/novo?idCrianca=" + idCrianca;
    }

    /** Visualização do contrato digital (secretaria, financeiro ou o próprio responsável). */
    @GetMapping("/cadastro/contrato/{id}")
    public String verContrato(@PathVariable("id") int id, Model model, HttpSession sessao) {
        Contrato contrato = contratoDAO.buscarPorId(id);
        if (contrato == null) {
            return Acesso.permitido(sessao, Acesso.RESPONSAVEL) ? "redirect:/portal" : "redirect:/cadastro";
        }
        boolean titular = Acesso.permitido(sessao, Acesso.RESPONSAVEL)
                && contrato.getResponsavel().getId() == Acesso.usuarioId(sessao);
        if (!titular && !Acesso.permitido(sessao, Acesso.SECRETARIA, Acesso.FINANCEIRO)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("contrato", contrato);
        model.addAttribute("pagamentos", pagamentoDAO.listarPorContrato(id));
        return "visao/tela-contrato";
    }

    /** UC06 Aceitar contrato digital (Responsável). */
    @PostMapping("/cadastro/contrato/{id}/aceitar")
    public String aceitarContrato(@PathVariable("id") int id, @RequestParam(value = "concordo", required = false) String concordo,
                                  HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.RESPONSAVEL)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            if (concordo == null) {
                throw new IllegalArgumentException("Marque que leu e concorda com o contrato.");
            }
            Contrato contrato = contratoDAO.buscarPorId(id);
            Responsavel responsavel = responsavelDAO.buscarPorId(Acesso.usuarioId(sessao));
            responsavel.aceitarContrato(contrato);
            contratoDAO.atualizar(contrato);
            LOG.info("[auditoria] contrato #{} aceito pelo responsável #{}", id, responsavel.getId());
            ra.addFlashAttribute("sucesso", "Contrato aceito! O financeiro vai gerar a cobrança.");
            return "redirect:/portal";
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            Contrato contrato = contratoDAO.buscarPorId(id);
            boolean titular = contrato != null && contrato.getResponsavel().getId() == Acesso.usuarioId(sessao);
            return titular ? "redirect:/cadastro/contrato/" + id : "redirect:/portal";
        }
    }

    private void preencherResponsavel(Responsavel r, Map<String, String> dados) {
        r.setNome(AgendamentoController.obrigatorio(dados, "nomeResponsavel", "Informe o nome do responsável."));
        String cpf = dados.get("cpf") == null ? "" : dados.get("cpf").trim();
        if (!cpf.isEmpty() && responsavelDAO.cpfEmUso(cpf, r.getId())) {
            throw new IllegalArgumentException("Este CPF já está cadastrado para outro responsável. Confira o número digitado.");
        }
        r.setCpf(cpf.isEmpty() ? null : cpf); // CPF vazio fica nulo para não repetir "" no banco
        r.setTelefone(dados.get("telefone"));
        r.setEmail(dados.get("email"));
        r.setParentesco(dados.get("parentesco"));
        r.setEndereco(dados.get("endereco"));
    }

    private void preencherCrianca(Crianca c, Map<String, String> dados) {
        c.setNome(AgendamentoController.obrigatorio(dados, "nome", "Informe o nome da criança."));
        c.setDataNascimento(data(dados.get("dataNascimento")));
        c.setDiagnostico(dados.get("diagnostico"));
        c.setObservacoes(dados.get("observacoes"));
    }

    private static LocalDate data(String texto) {
        return texto == null || texto.isBlank() ? null : LocalDate.parse(texto);
    }
}
