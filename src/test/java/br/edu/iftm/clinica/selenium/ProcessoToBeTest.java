package br.edu.iftm.clinica.selenium;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Teste de sistema (Selenium) do processo TO-BE inteiro, na ordem do Diagrama de Atividades:
 * solicitar → consultar agenda → propor horário → cadastrar → contrato → aceite → cobrança →
 * pagamento (boleto recusado + lembrete, depois PIX) → validação → confirmação → sessão com jogos →
 * relatório (rascunho, incompleto, finalizar, reabrir) → publicação automática → acesso pela família.
 *
 * Cada execução cria um responsável e uma criança novos, então pode ser rodado várias vezes.
 * Os métodos rodam em ordem (@Order) e um depende do anterior.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ProcessoToBeTest extends BaseSeleniumTest {

    private static final String CODIGO = String.valueOf(System.currentTimeMillis() % 1_000_000);
    private static final String LOGIN_RESPONSAVEL = "teste" + CODIGO;
    private static final String NOME_RESPONSAVEL = "Responsável Teste " + CODIGO;
    private static final String NOME_CRIANCA = "Criança Teste " + CODIGO;
    /** CPF único a cada execução (o CPF não pode repetir no banco). */
    private static final String CPF_NOVO = String.format("%03d.%03d.%03d-%02d",
            System.currentTimeMillis() / 1_000_000_000L % 1000, Long.parseLong(CODIGO) / 1000, Long.parseLong(CODIGO) % 1000, 99);

    /** Quadro "Relatórios de evolução" do portal do responsável. */
    private static final String RELATORIOS_DO_PORTAL = "//h2[contains(., 'Relatórios de evolução')]/ancestor::section";

    /** Momento em que o relatório foi finalizado (para medir o RNF04). */
    private static long finalizadoEm;

    // ------------------------------------------------------------------
    // Responsável e Secretaria
    // ------------------------------------------------------------------

    @Test
    @Order(1)
    @DisplayName("CT07 - UC01 Responsável novo solicita atendimento pelo site")
    void ct07SolicitarAtendimento() {
        sair();
        abrir("/agendamento/solicitar");
        digitar(By.id("nome"), NOME_RESPONSAVEL);
        digitar(By.id("telefone"), "(34) 99999-0000");
        digitar(By.id("email"), LOGIN_RESPONSAVEL + "@teste.com");
        digitar(By.id("login"), LOGIN_RESPONSAVEL);
        digitar(By.id("senha"), SENHA_PADRAO);
        digitar(By.id("nomeCrianca"), NOME_CRIANCA);
        definirValor(By.id("dataNascimento"), "2019-05-10");
        // Sábado: a clínica não atende, para testar o "Há horário disponível? Não".
        definirValor(By.id("dataHora"), sabadoFuturo());
        evidencia("CT07a-formulario-solicitacao");
        clicarBotao("Enviar solicitação");

        assertTrue(mensagemSucesso().startsWith("Solicitação enviada!"));
        assertEquals("/portal", caminhoAtual());
        evidencia("CT07b-solicitacao-enviada");
    }

    @Test
    @Order(2)
    @DisplayName("CT08 - UC03 Secretaria consulta a agenda: horário de sábado aparece como indisponível")
    void ct08HorarioIndisponivel() {
        entrar("secretaria", SENHA_PADRAO);
        WebElement linha = linhaComTexto(NOME_CRIANCA);

        assertTrue(linha.getText().contains(NOME_RESPONSAVEL));
        assertEquals("Não", linha.findElement(By.cssSelector(".status.alerta")).getText());
        assertTrue(linha.findElements(By.linkText("Cadastrar criança e responsável")).isEmpty(),
                "Não pode cadastrar se não há horário disponível");
        evidencia("CT08-horario-indisponivel");
    }

    @Test
    @Order(3)
    @DisplayName("CT09 - UC04 Secretaria propõe novo horário e ele passa a estar disponível")
    void ct09ProporNovoHorario() {
        WebElement linha = linhaComTexto(NOME_CRIANCA);
        definirValor(linha.findElement(By.name("novaDataHora")), diaUtilFuturo(20 + (int) (Long.parseLong(CODIGO) % 300), 8 + (int) (Long.parseLong(CODIGO) % 9)));
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//button[normalize-space()='Propor novo horário']"));

        assertTrue(mensagemSucesso().startsWith("Novo horário proposto para " + NOME_CRIANCA));
        WebElement atualizada = linhaComTexto(NOME_CRIANCA);
        assertEquals("Sim", atualizada.findElement(By.cssSelector(".status.ok")).getText());
        evidencia("CT09-novo-horario-disponivel");
    }

    @Test
    @Order(4)
    @DisplayName("CT10 - UC02 CPF que já existe é recusado com mensagem clara")
    void ct10CpfRepetido() {
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//a[normalize-space()='Cadastrar criança e responsável']"));
        digitar(By.name("cpf"), "444.444.444-44"); // CPF da Maria, que já está cadastrada
        clicarBotao("Salvar cadastro e agendar");

        String erro = mensagemErro();
        evidencia("CT10-cpf-repetido");
        assertTrue(caminhoAtual().startsWith("/cadastro/agendamento/"), "Não pode salvar com CPF repetido");
        assertTrue(erro.contains("CPF") && !erro.contains("ERROR"),
                "A mensagem deve explicar que o CPF já existe, sem mostrar o erro do banco. Mensagem atual: " + erro);
    }

    @Test
    @Order(5)
    @DisplayName("CT11 - UC02 Secretaria completa o cadastro da criança e do responsável")
    void ct11CompletarCadastro() {
        abrir("/agendamento");
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//a[normalize-space()='Cadastrar criança e responsável']"));
        digitar(By.name("cpf"), CPF_NOVO);
        digitar(By.name("parentesco"), "Mãe");
        digitar(By.name("diagnostico"), "TEA nível 1 (teste)");
        evidencia("CT11a-formulario-cadastro");
        clicarBotao("Salvar cadastro e agendar");

        assertEquals("Cadastro salvo e sessão agendada. Agora gere o contrato digital.", mensagemSucesso());
        assertEquals("/cadastro/contrato/novo", caminhoAtual());
        evidencia("CT11b-cadastro-salvo");
    }

    @Test
    @Order(6)
    @DisplayName("CT12 - UC05 Secretaria gera o contrato digital; confirmação fica bloqueada sem pagamento")
    void ct12GerarContrato() {
        WebElement valor = navegador.findElement(By.id("valorMensal"));
        assertEquals("450,00", valor.getAttribute("value"));
        clicarBotao("Gerar contrato digital");
        assertTrue(mensagemSucesso().startsWith("Contrato digital gerado."));
        evidencia("CT12a-contrato-gerado");

        abrir("/agendamento");
        WebElement confirmar = linhaComTexto(NOME_CRIANCA).findElement(By.xpath(".//button[normalize-space()='Confirmar e notificar']"));
        assertFalse(confirmar.isEnabled(), "Não pode confirmar o agendamento antes do pagamento confirmado");
        evidencia("CT12b-confirmacao-bloqueada");
    }

    @Test
    @Order(7)
    @DisplayName("CT13 - UC06 Responsável só aceita o contrato marcando \"Li e concordo\"")
    void ct13AceitarContrato() {
        entrar(LOGIN_RESPONSAVEL, SENHA_PADRAO);
        assertTrue(navegador.getPageSource().contains("Contrato aguardando seu aceite"));
        clicarLink("Ler e aceitar o contrato");
        String enderecoContrato = caminhoAtual();

        // Sem marcar "Li e concordo", o navegador não deixa enviar.
        clicarBotao("Aceitar contrato digital");
        assertEquals(enderecoContrato, caminhoAtual(), "Aceitou sem marcar \"Li e concordo\"");
        evidencia("CT13a-aceite-sem-concordar");

        clicar(By.name("concordo"));
        clicarBotao("Aceitar contrato digital");

        assertEquals("Contrato aceito! O financeiro vai gerar a cobrança.", mensagemSucesso());
        evidencia("CT13b-contrato-aceito");
    }

    // ------------------------------------------------------------------
    // Financeiro e pagamento
    // ------------------------------------------------------------------

    @Test
    @Order(8)
    @DisplayName("CT14 - UC07 Financeiro gera a cobrança do contrato")
    void ct14GerarCobranca() {
        entrar("financeiro", SENHA_PADRAO);
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//button[normalize-space()='Gerar cobrança']"));

        assertEquals("Cobrança gerada para " + NOME_CRIANCA + ".", mensagemSucesso());
        evidencia("CT14-cobranca-gerada");
    }

    @Test
    @Order(9)
    @DisplayName("CT15 - UC08 Pagamento por boleto não é aprovado na hora")
    void ct15PagarComBoleto() {
        entrar(LOGIN_RESPONSAVEL, SENHA_PADRAO);
        clicarLink("Pagar online");
        new Select(navegador.findElement(By.id("formaPagamento"))).selectByValue("BOLETO");
        pausa();
        evidencia("CT15a-pagamento-boleto");
        clicarBotao("Pagar agora");

        assertEquals("O pagamento ainda não foi aprovado pelo gateway. O financeiro vai verificar.", mensagemErro());
        evidencia("CT15b-boleto-nao-aprovado");
    }

    @Test
    @Order(10)
    @DisplayName("CT16 - UC09/UC10 Pagamento não confirmado gera lembrete de cobrança ao responsável")
    void ct16ValidarSemPagamentoEnviaLembrete() {
        entrar("financeiro", SENHA_PADRAO);
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//button[contains(normalize-space(), 'lembrete')]"));

        assertEquals("Pagamento não confirmado. Um lembrete de cobrança foi enviado ao responsável.", mensagemErro());
        evidencia("CT16a-lembrete-enviado");

        entrar(LOGIN_RESPONSAVEL, SENHA_PADRAO);
        assertTrue(navegador.getPageSource().toLowerCase().contains("lembrete"),
                "O lembrete de cobrança deve aparecer nas notificações do responsável");
        evidencia("CT16b-lembrete-no-portal");
    }

    @Test
    @Order(11)
    @DisplayName("CT17 - UC08 Pagamento por PIX é aprovado na hora")
    void ct17PagarComPix() {
        clicarLink("Pagar online");
        new Select(navegador.findElement(By.id("formaPagamento"))).selectByValue("PIX");
        clicarBotao("Pagar agora");

        assertEquals("Pagamento enviado! Agora o financeiro vai validar.", mensagemSucesso());
        evidencia("CT17-pix-aprovado");
    }

    @Test
    @Order(12)
    @DisplayName("CT18 - UC09 Financeiro valida o pagamento")
    void ct18ValidarPagamento() {
        entrar("financeiro", SENHA_PADRAO);
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//button[normalize-space()='Validar pagamento']"));

        assertEquals("Pagamento confirmado. A secretaria já pode confirmar o agendamento.", mensagemSucesso());
        evidencia("CT18-pagamento-confirmado");
    }

    @Test
    @Order(13)
    @DisplayName("CT19 - UC11 Secretaria confirma o agendamento e notifica o responsável")
    void ct19ConfirmarAgendamento() {
        entrar("secretaria", SENHA_PADRAO);
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//button[normalize-space()='Confirmar e notificar']"));

        assertEquals("Agendamento confirmado e responsável notificado.", mensagemSucesso());
        evidencia("CT19-agendamento-confirmado");
    }

    // ------------------------------------------------------------------
    // Psicopedagogia: sessão, jogos e relatório
    // ------------------------------------------------------------------

    @Test
    @Order(14)
    @DisplayName("CT20 - UC12/UC13 Psicopedagoga faz a sessão com jogo digital e jogos físicos")
    void ct20RealizarSessao() {
        entrar("ana", SENHA_PADRAO);
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//button[normalize-space()='Iniciar sessão']"));
        assertTrue(caminhoAtual().startsWith("/sessao/"));
        caminhoSessao = caminhoAtual();

        clicar(By.xpath("(//a[normalize-space()='Aplicar'])[1]"));
        digitar(By.id("resultado"), "Acertou 8 de 10 pares (teste automatizado).");
        evidencia("CT20a-jogo-digital");
        clicarBotao("Registrar resultado");
        assertTrue(mensagemSucesso().contains("registrado"));

        abrir(caminhoSessao);
        digitar(By.id("jogosFisicos"), "Quebra-cabeça de 12 peças e blocos de encaixe por cor.");
        evidencia("CT20b-jogos-fisicos");
        clicarBotao("Encerrar sessão e preencher relatório");

        assertEquals("Sessão encerrada. Preencha o relatório de evolução pelo modelo padrão.", mensagemSucesso());
        evidencia("CT20c-sessao-encerrada");
    }

    @Test
    @Order(15)
    @DisplayName("CT21 - UC15 Salvar rascunho do relatório")
    void ct21SalvarRascunho() {
        List<WebElement> campos = camposDoRelatorio();
        assertTrue(campos.size() >= 2, "O modelo padrão deve ter vários campos");
        campos.get(0).clear();
        campos.get(0).sendKeys("Rascunho: criança participativa (teste).");
        clicarBotao("Salvar rascunho");

        assertEquals("Rascunho salvo.", mensagemSucesso());
        assertEquals("Rascunho: criança participativa (teste).", camposDoRelatorio().get(0).getAttribute("value"));
        evidencia("CT21-rascunho-salvo");
    }

    @Test
    @Order(16)
    @DisplayName("CT22 - Relatório incompleto não é finalizado (gateway \"Relatório completo?\")")
    void ct22RelatorioIncompleto() {
        List<WebElement> campos = camposDoRelatorio();
        campos.get(campos.size() - 1).clear();
        clicarBotao("Finalizar e disponibilizar");

        assertEquals("Relatório incompleto: foi salvo como rascunho. Revise e preencha todos os campos.", mensagemErro());
        evidencia("CT22-relatorio-incompleto");
    }

    @Test
    @Order(17)
    @DisplayName("CT23 - UC19 Finalizar relatório e reabrir para correção dentro dos 30 s")
    void ct23FinalizarEReabrir() {
        preencherTodosOsCampos();
        clicarBotao("Finalizar e disponibilizar");
        assertTrue(mensagemSucesso().startsWith("Relatório finalizado."));
        evidencia("CT23a-relatorio-finalizado");

        clicarBotao("Reabrir para correção");
        assertEquals("Relatório reaberto para correção. Ele volta a ficar Em Elaboração.", mensagemSucesso());
        evidencia("CT23b-relatorio-reaberto");

        preencherTodosOsCampos();
        clicarBotao("Finalizar e disponibilizar");
        finalizadoEm = System.currentTimeMillis();
        assertTrue(mensagemSucesso().startsWith("Relatório finalizado."));
    }

    @Test
    @Order(18)
    @DisplayName("CT24 - RNF04 Relatório chega ao responsável em menos de 1 minuto")
    void ct24PublicacaoAutomaticaEmMenosDeUmMinuto() throws InterruptedException {
        assertTrue(finalizadoEm > 0, "O CT23 precisa ter finalizado o relatório");
        entrar(LOGIN_RESPONSAVEL, SENHA_PADRAO);
        boolean disponivel = false;
        while (System.currentTimeMillis() - finalizadoEm < 70_000) {
            abrir("/portal");
            if (!navegador.findElements(By.xpath(RELATORIOS_DO_PORTAL + "//tr[td[contains(normalize-space(), '"
                    + NOME_CRIANCA + "')]]//span[normalize-space()='Disponível']")).isEmpty()) {
                disponivel = true;
                break;
            }
            Thread.sleep(2000);
        }
        long segundos = (System.currentTimeMillis() - finalizadoEm) / 1000;
        System.out.println("CT24: relatório publicado em " + segundos + " segundos.");

        assertTrue(disponivel, "O relatório não foi publicado");
        assertTrue(segundos < 60, "Publicou em " + segundos + " s (o limite é 60 s)");
        evidencia("CT24-relatorio-disponivel-" + segundos + "s");
    }

    @Test
    @Order(19)
    @DisplayName("CT25 - UC16 Responsável abre o relatório e ele passa a Visualizado")
    void ct25AcessarRelatorio() {
        clicar(By.xpath("//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]//a[normalize-space()='Abrir']"));
        String pagina = navegador.getPageSource();
        assertTrue(pagina.contains("Campo preenchido pelo teste automatizado"));
        evidencia("CT25a-relatorio-aberto");

        abrir("/portal");
        WebElement status = linhaRelatorioNoPortal().findElement(By.cssSelector(".status"));
        assertEquals("Visualizado", status.getText());
        evidencia("CT25b-relatorio-visualizado");
    }

    // ------------------------------------------------------------------

    /** Endereço da sessão iniciada no CT20, por exemplo /sessao/7. */
    private static String caminhoSessao;

    private static List<WebElement> camposDoRelatorio() {
        return navegador.findElements(By.cssSelector("form textarea[id^='campo']"));
    }

    private static void preencherTodosOsCampos() {
        int i = 1;
        for (WebElement campo : camposDoRelatorio()) {
            campo.clear();
            campo.sendKeys("Campo preenchido pelo teste automatizado (" + i++ + ").");
        }
        pausa();
    }

    private static WebElement linhaRelatorioNoPortal() {
        WebElement linha = navegador.findElement(By.xpath(
                RELATORIOS_DO_PORTAL + "//tr[td[contains(normalize-space(), '" + NOME_CRIANCA + "')]]"));
        assertNotNull(linha);
        return linha;
    }
}
