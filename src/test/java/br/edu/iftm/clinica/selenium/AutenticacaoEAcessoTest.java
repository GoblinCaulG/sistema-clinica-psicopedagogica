package br.edu.iftm.clinica.selenium;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes de sistema (Selenium) do login e do controle de acesso por perfil.
 * Requisitos cobertos: UC00 Autenticar usuário e RNF01 (LGPD / acesso por perfil).
 * Usa os usuários de exemplo do data.sql (senha 123456).
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AutenticacaoEAcessoTest extends BaseSeleniumTest {

    @Test
    @Order(1)
    @DisplayName("CT01 - Login com senha errada é recusado")
    void ct01LoginComSenhaErrada() {
        entrar("maria", "senhaErrada");

        assertEquals("Login ou senha inválidos.", mensagemErro());
        assertEquals("/login", caminhoAtual());
        evidencia("CT01-login-senha-errada");
    }

    @Test
    @Order(2)
    @DisplayName("CT02 - Cada perfil entra no seu próprio painel")
    void ct02CadaPerfilEntraNoSeuPainel() {
        String[][] perfis = {
                {"maria", "/portal"},          // Responsável
                {"secretaria", "/agendamento"}, // Secretaria
                {"ana", "/sessao"},            // Psicopedagoga
                {"financeiro", "/pagamento"}   // Financeiro
        };
        for (String[] perfil : perfis) {
            entrar(perfil[0], SENHA_PADRAO);
            assertEquals(perfil[1], caminhoAtual(), "Painel errado para o login " + perfil[0]);
            evidencia("CT02-painel-" + perfil[0]);
        }
    }

    @Test
    @Order(3)
    @DisplayName("CT03 - Sem login, as telas internas mandam para o login")
    void ct03SemLoginNaoAcessaTelasInternas() {
        sair();
        for (String tela : new String[]{"/agendamento", "/pagamento", "/sessao", "/portal"}) {
            abrir(tela);
            assertEquals("/login", caminhoAtual(), "A tela " + tela + " abriu sem login");
        }
        evidencia("CT03-sem-login");
    }

    @Test
    @Order(4)
    @DisplayName("CT04 - Responsável não acessa a tela do financeiro")
    void ct04ResponsavelNaoAcessaFinanceiro() {
        entrar("maria", SENHA_PADRAO);
        abrir("/pagamento");

        assertEquals("/portal", caminhoAtual());
        assertFalse(navegador.getPageSource().contains("Cobranças e pagamentos"));
        evidencia("CT04-responsavel-bloqueado-financeiro");
    }

    @Test
    @Order(5)
    @DisplayName("CT05 - Financeiro não abre relatório de evolução (dado sensível, LGPD)")
    void ct05FinanceiroNaoAbreRelatorio() {
        entrar("financeiro", SENHA_PADRAO);
        abrir("/relatorio/1");

        assertEquals("/pagamento", caminhoAtual());
        evidencia("CT05-financeiro-bloqueado-relatorio");
    }

    @Test
    @Order(6)
    @DisplayName("CT06 - Sair encerra a sessão do usuário")
    void ct06SairEncerraSessao() {
        entrar("secretaria", SENHA_PADRAO);
        clicarLink("Sair");
        abrir("/agendamento");

        assertEquals("/login", caminhoAtual());
        assertTrue(existe(By.id("login")));
        evidencia("CT06-sair");
    }
}
