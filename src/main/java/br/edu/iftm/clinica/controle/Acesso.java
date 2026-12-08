package br.edu.iftm.clinica.controle;

import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;

/**
 * Controle de acesso por perfil (UC00 Autenticar usuário / RNF01).
 * Guarda na sessão HTTP quem está logado e com qual perfil.
 */
public final class Acesso {

    public static final String RESPONSAVEL = "RESPONSAVEL";
    public static final String SECRETARIA = "SECRETARIA";
    public static final String PSICOPEDAGOGA = "PSICOPEDAGOGA";
    public static final String FINANCEIRO = "FINANCEIRO";

    static final String ATR_ID = "usuarioId";
    static final String ATR_NOME = "usuarioNome";
    static final String ATR_PERFIL = "perfil";
    static final String REDIRECT_LOGIN = "redirect:/login";

    private Acesso() {
    }

    static void entrar(HttpSession sessao, int id, String nome, String perfil) {
        sessao.setAttribute(ATR_ID, id);
        sessao.setAttribute(ATR_NOME, nome);
        sessao.setAttribute(ATR_PERFIL, perfil);
    }

    static boolean permitido(HttpSession sessao, String... perfis) {
        Object perfil = sessao.getAttribute(ATR_PERFIL);
        if (perfil == null) {
            return false;
        }
        for (String p : perfis) {
            if (p.equals(perfil)) {
                return true;
            }
        }
        return false;
    }

    static int usuarioId(HttpSession sessao) {
        Object id = sessao.getAttribute(ATR_ID);
        return id == null ? 0 : (Integer) id;
    }

    static String perfil(HttpSession sessao) {
        Object perfil = sessao.getAttribute(ATR_PERFIL);
        return perfil == null ? "" : perfil.toString();
    }

    /** Dados usados pelo cabeçalho de todas as telas. */
    static void preparar(Model model, HttpSession sessao) {
        model.addAttribute("perfil", perfil(sessao));
        model.addAttribute("usuarioNome", sessao.getAttribute(ATR_NOME));
    }

    static String painelDoPerfil(String perfil) {
        return switch (perfil) {
            case RESPONSAVEL -> "redirect:/portal";
            case SECRETARIA -> "redirect:/agendamento";
            case PSICOPEDAGOGA -> "redirect:/sessao";
            case FINANCEIRO -> "redirect:/pagamento";
            default -> REDIRECT_LOGIN;
        };
    }
}
