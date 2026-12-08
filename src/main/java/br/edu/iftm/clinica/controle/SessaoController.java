package br.edu.iftm.clinica.controle;

import br.edu.iftm.clinica.modelo.Agendamento;
import br.edu.iftm.clinica.modelo.JogoDigital;
import br.edu.iftm.clinica.modelo.ModeloRelatorio;
import br.edu.iftm.clinica.modelo.Psicopedagoga;
import br.edu.iftm.clinica.modelo.RelatorioEvolucao;
import br.edu.iftm.clinica.modelo.Sessao;
import br.edu.iftm.clinica.modelo.SessaoJogo;
import br.edu.iftm.clinica.perfil.Controlador;
import br.edu.iftm.clinica.persistencia.AgendamentoDAO;
import br.edu.iftm.clinica.persistencia.FuncionarioDAO;
import br.edu.iftm.clinica.persistencia.JogoDigitalDAO;
import br.edu.iftm.clinica.persistencia.ModeloRelatorioDAO;
import br.edu.iftm.clinica.persistencia.RelatorioDAO;
import br.edu.iftm.clinica.persistencia.SessaoDAO;
import br.edu.iftm.clinica.persistencia.SessaoJogoDAO;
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

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * «controlador» SessaoController - Módulo de Sessões e Jogos (Diagrama de Componentes).
 * Tela «boundary» TelaSessao.
 *
 * Fluxo do Diagrama de Atividades TO-BE (Psicopedagogia):
 * Iniciar sessão no sistema (UC12) -> fork [Aplicar jogos digitais do sistema (UC13) | Aplicar jogos físicos didáticos]
 * -> join -> Preencher relatório pelo modelo padrão (RelatorioController).
 */
@Controller
@Controlador(rotaBase = "/sessao")
public class SessaoController {

    static final String CAMPO_JOGOS_DIGITAIS = "Jogos digitais aplicados";
    static final String CAMPO_JOGOS_FISICOS = "Jogos físicos aplicados";

    private static final Logger LOG = LoggerFactory.getLogger(SessaoController.class);

    private final SessaoDAO sessaoDAO;
    private final AgendamentoDAO agendamentoDAO;
    private final FuncionarioDAO funcionarioDAO;
    private final ModeloRelatorioDAO modeloRelatorioDAO;
    private final RelatorioDAO relatorioDAO;
    private final JogoDigitalDAO jogoDigitalDAO;
    private final SessaoJogoDAO sessaoJogoDAO;

    public SessaoController(SessaoDAO sessaoDAO, AgendamentoDAO agendamentoDAO, FuncionarioDAO funcionarioDAO,
                            ModeloRelatorioDAO modeloRelatorioDAO, RelatorioDAO relatorioDAO,
                            JogoDigitalDAO jogoDigitalDAO, SessaoJogoDAO sessaoJogoDAO) {
        this.sessaoDAO = sessaoDAO;
        this.agendamentoDAO = agendamentoDAO;
        this.funcionarioDAO = funcionarioDAO;
        this.modeloRelatorioDAO = modeloRelatorioDAO;
        this.relatorioDAO = relatorioDAO;
        this.jogoDigitalDAO = jogoDigitalDAO;
        this.sessaoJogoDAO = sessaoJogoDAO;
    }

    @GetMapping("/sessao")
    public String telaSessao(Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        List<Sessao> minhas = sessaoDAO.listarPorPsicopedagoga(Acesso.usuarioId(sessao));
        Map<Integer, RelatorioEvolucao> relatorios = new HashMap<>();
        for (Sessao s : minhas) {
            relatorios.put(s.getId(), relatorioDAO.buscarPorSessao(s.getId()));
        }
        model.addAttribute("agenda", agendamentoDAO.listarConfirmadosSemSessao());
        model.addAttribute("sessoes", minhas);
        model.addAttribute("relatorios", relatorios);
        return "visao/tela-sessao";
    }

    /** UC12 Registrar sessão - "Iniciar sessão no sistema". */
    @PostMapping("/sessao/iniciar/{idAgendamento}")
    public String iniciarSessao(@PathVariable("idAgendamento") int idAgendamento, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Psicopedagoga psicopedagoga = (Psicopedagoga) funcionarioDAO.buscarPorId(Acesso.usuarioId(sessao));
            Agendamento agendamento = agendamentoDAO.buscarPorId(idAgendamento);
            ModeloRelatorio modelo = modeloRelatorioDAO.buscarPadrao();
            Sessao s = psicopedagoga.iniciarSessao(agendamento, modelo);
            sessaoDAO.inserir(s);
            relatorioDAO.inserir(s.getRelatorio());
            LOG.info("[auditoria] sessão #{} iniciada (agendamento #{})", s.getId(), idAgendamento);
            return "redirect:/sessao/" + s.getId();
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            return "redirect:/sessao";
        }
    }

    /** Sessão em andamento: jogos digitais e físicos (fork do Diagrama de Atividades). */
    @GetMapping("/sessao/{id}")
    public String telaSessaoEmAndamento(@PathVariable("id") int id, Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Sessao s = sessaoDAO.buscarPorId(id);
        if (s == null || s.getPsicopedagoga().getId() != Acesso.usuarioId(sessao)) {
            return "redirect:/sessao";
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("sessao", s);
        model.addAttribute("jogos", jogoDigitalDAO.listar());
        model.addAttribute("jogosAplicados", sessaoJogoDAO.listarPorSessao(id));
        model.addAttribute("relatorio", relatorioDAO.buscarPorSessao(id));
        return "visao/tela-sessao-andamento";
    }

    /** UC13 Aplicar jogos digitais - tela do jogo. */
    @GetMapping("/sessao/{id}/jogo/{idJogo}")
    public String telaJogo(@PathVariable("id") int id, @PathVariable("idJogo") int idJogo, Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Sessao s = sessaoDAO.buscarPorId(id);
        JogoDigital jogo = jogoDigitalDAO.buscarPorId(idJogo);
        if (s == null || jogo == null || s.getPsicopedagoga().getId() != Acesso.usuarioId(sessao)) {
            return "redirect:/sessao";
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("sessao", s);
        model.addAttribute("jogo", jogo);
        return "visao/tela-jogo";
    }

    /** UC13 Aplicar jogos digitais - registra o resultado (SessaoJogo). */
    @PostMapping("/sessao/{id}/jogo/{idJogo}")
    public String aplicarJogoDigital(@PathVariable("id") int id, @PathVariable("idJogo") int idJogo,
                                     @RequestParam(value = "resultado", required = false) String resultado,
                                     HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Sessao s = sessaoDAO.buscarPorId(id);
            JogoDigital jogo = jogoDigitalDAO.buscarPorId(idJogo);
            if (s.getPsicopedagoga().getId() != Acesso.usuarioId(sessao)) {
                throw new IllegalStateException("Esta sessão é conduzida por outra psicopedagoga.");
            }
            jogo.executar(s, resultado);
            SessaoJogo aplicacao = s.getJogosAplicados().get(s.getJogosAplicados().size() - 1);
            sessaoJogoDAO.inserir(aplicacao);
            LOG.info("[auditoria] jogo #{} aplicado na sessão #{}", idJogo, id);
            ra.addFlashAttribute("sucesso", "Resultado de \"" + jogo.getNome() + "\" registrado.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/sessao/" + id;
    }

    /**
     * Join do Diagrama de Atividades: encerra a sessão (evento encerrarSessao do Diagrama de Estados) e abre o
     * relatório pelo modelo padrão já com os jogos digitais e físicos aplicados.
     */
    @PostMapping("/sessao/{id}/encerrar")
    public String encerrarSessao(@PathVariable("id") int id,
                                 @RequestParam(value = "jogosFisicos", required = false) String jogosFisicos,
                                 HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            Sessao s = sessaoDAO.buscarPorId(id);
            if (s.getPsicopedagoga().getId() != Acesso.usuarioId(sessao)) {
                throw new IllegalStateException("Esta sessão é conduzida por outra psicopedagoga.");
            }
            RelatorioEvolucao relatorio = relatorioDAO.buscarPorSessao(id);
            s.setRelatorio(relatorio);
            relatorio.setSessao(s);
            Map<String, String> valores = new LinkedHashMap<>(relatorio.getValores());
            StringJoiner digitais = new StringJoiner("\n");
            for (SessaoJogo sj : sessaoJogoDAO.listarPorSessao(id)) {
                digitais.add(sj.getJogo().getNome() + ": " + sj.getResultado());
            }
            if (valores.containsKey(CAMPO_JOGOS_DIGITAIS) && digitais.length() > 0) {
                valores.put(CAMPO_JOGOS_DIGITAIS, digitais.toString());
            }
            if (valores.containsKey(CAMPO_JOGOS_FISICOS) && jogosFisicos != null && !jogosFisicos.isBlank()) {
                valores.put(CAMPO_JOGOS_FISICOS, jogosFisicos.trim());
            }
            relatorio.preencherCampos(valores);
            s.encerrar();
            sessaoDAO.atualizar(s);
            relatorioDAO.atualizar(relatorio);
            LOG.info("[auditoria] sessão #{} encerrada ({} min)", id, s.getDuracaoMin());
            ra.addFlashAttribute("sucesso", "Sessão encerrada. Preencha o relatório de evolução pelo modelo padrão.");
            return "redirect:/relatorio/sessao/" + id;
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
            return "redirect:/sessao/" + id;
        }
    }

    // ===================== UC20 Gerenciar catálogo de jogos =====================

    @GetMapping("/sessao/jogos")
    public String telaCatalogoJogos(@RequestParam(value = "editar", required = false) Integer editar,
                                    Model model, HttpSession sessao) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        Acesso.preparar(model, sessao);
        model.addAttribute("jogos", jogoDigitalDAO.listar());
        JogoDigital emEdicao = editar == null ? null : jogoDigitalDAO.buscarPorId(editar);
        model.addAttribute("jogo", emEdicao == null ? new JogoDigital() : emEdicao);
        return "visao/tela-jogos-catalogo";
    }

    @PostMapping("/sessao/jogos")
    public String salvarJogo(@RequestParam("id") int id, @RequestParam("nome") String nome,
                             @RequestParam("habilidadeTrabalhada") String habilidade,
                             @RequestParam("faixaEtaria") String faixaEtaria,
                             HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        if (nome == null || nome.isBlank()) {
            ra.addFlashAttribute("erro", "Informe o nome do jogo.");
            return "redirect:/sessao/jogos";
        }
        JogoDigital jogo = id > 0 ? jogoDigitalDAO.buscarPorId(id) : new JogoDigital();
        jogo.setNome(nome.trim());
        jogo.setHabilidadeTrabalhada(habilidade);
        jogo.setFaixaEtaria(faixaEtaria);
        if (id > 0) {
            jogoDigitalDAO.atualizar(jogo);
        } else {
            jogoDigitalDAO.inserir(jogo);
        }
        LOG.info("[auditoria] jogo #{} salvo no catálogo", jogo.getId());
        ra.addFlashAttribute("sucesso", "Jogo \"" + jogo.getNome() + "\" salvo no catálogo.");
        return "redirect:/sessao/jogos";
    }

    @PostMapping("/sessao/jogos/{id}/excluir")
    public String excluirJogo(@PathVariable("id") int id, HttpSession sessao, RedirectAttributes ra) {
        if (!Acesso.permitido(sessao, Acesso.PSICOPEDAGOGA)) {
            return Acesso.REDIRECT_LOGIN;
        }
        try {
            jogoDigitalDAO.excluir(id);
            ra.addFlashAttribute("sucesso", "Jogo removido do catálogo.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erro", AgendamentoController.mensagem(e));
        }
        return "redirect:/sessao/jogos";
    }
}
