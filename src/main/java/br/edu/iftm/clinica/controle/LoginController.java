package br.edu.iftm.clinica.controle;

import br.edu.iftm.clinica.modelo.Funcionario;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.perfil.Controlador;
import br.edu.iftm.clinica.persistencia.FuncionarioDAO;
import br.edu.iftm.clinica.persistencia.ResponsavelDAO;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * «controlador» LoginController - UC00 Autenticar usuário.
 * Página inicial do site, login de responsáveis e funcionários e saída do sistema.
 */
@Controller
@Controlador(rotaBase = "/")
public class LoginController {

    private static final Logger LOG = LoggerFactory.getLogger(LoginController.class);

    private final ResponsavelDAO responsavelDAO;
    private final FuncionarioDAO funcionarioDAO;

    public LoginController(ResponsavelDAO responsavelDAO, FuncionarioDAO funcionarioDAO) {
        this.responsavelDAO = responsavelDAO;
        this.funcionarioDAO = funcionarioDAO;
    }

    @GetMapping("/")
    public String inicio(Model model, HttpSession sessao) {
        Acesso.preparar(model, sessao);
        return "visao/tela-inicial";
    }

    @GetMapping("/login")
    public String telaLogin(Model model, HttpSession sessao) {
        if (!Acesso.perfil(sessao).isEmpty()) {
            return Acesso.painelDoPerfil(Acesso.perfil(sessao));
        }
        Acesso.preparar(model, sessao);
        return "visao/tela-login";
    }

    @PostMapping("/login")
    public String autenticar(@RequestParam("login") String login, @RequestParam("senha") String senha,
                             HttpSession sessao, RedirectAttributes ra) {
        Responsavel responsavel = responsavelDAO.buscarPorLogin(login.trim());
        if (responsavel != null && responsavel.autenticar(senha)) {
            Acesso.entrar(sessao, responsavel.getId(), responsavel.getNome(), Acesso.RESPONSAVEL);
            LOG.info("[auditoria] login do responsável #{}", responsavel.getId());
            return Acesso.painelDoPerfil(Acesso.RESPONSAVEL);
        }
        Funcionario funcionario = funcionarioDAO.buscarPorLogin(login.trim());
        if (funcionario != null && funcionario.autenticar(senha)) {
            Acesso.entrar(sessao, funcionario.getId(), funcionario.getNome(), funcionario.getCargo());
            LOG.info("[auditoria] login do funcionário #{} ({})", funcionario.getId(), funcionario.getCargo());
            return Acesso.painelDoPerfil(funcionario.getCargo());
        }
        ra.addFlashAttribute("erro", "Login ou senha inválidos.");
        return Acesso.REDIRECT_LOGIN;
    }

    @GetMapping("/sair")
    public String sair(HttpSession sessao) {
        sessao.invalidate();
        return "redirect:/";
    }
}
