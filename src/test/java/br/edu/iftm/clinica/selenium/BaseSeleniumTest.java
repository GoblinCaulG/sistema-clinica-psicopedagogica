package br.edu.iftm.clinica.selenium;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.extension.TestWatcher;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base dos testes de sistema com Selenium WebDriver (TCD - Parte 3, item 10).
 *
 * O Selenium abre o Google Chrome e usa o sistema como uma pessoa usaria:
 * digita nos campos, clica nos botões e confere o que aparece na tela.
 *
 * Pré-condição de todos os testes: o sistema precisa estar rodando
 * (rode a ClinicaApplication no IntelliJ antes). Se não estiver, os testes
 * são ignorados (não contam como erro).
 *
 * Opções (VM options no IntelliJ):
 *   -Dheadless=true   roda sem mostrar o navegador
 *   -Dpausa=600       espera 600 ms entre as ações (bom para apresentar)
 *   -Durl=http://...  outro endereço do sistema
 */
public abstract class BaseSeleniumTest {

    protected static final String URL = System.getProperty("url", "http://localhost:8085");
    protected static final String SENHA_PADRAO = "123456";
    private static final long PAUSA_MS = Long.getLong("pausa", 0L);
    private static final Path PASTA_EVIDENCIAS = Path.of("target", "evidencias-selenium");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** Se um teste falhar, salva um print da tela com o nome do caso (FALHA-CTxx). */
    @RegisterExtension
    static final TestWatcher PRINT_NA_FALHA = new TestWatcher() {
        @Override
        public void testFailed(ExtensionContext contexto, Throwable causa) {
            if (navegador != null) {
                evidencia("FALHA-" + contexto.getDisplayName().split(" ")[0]);
            }
        }
    };

    protected static WebDriver navegador;
    protected static WebDriverWait espera;

    @BeforeAll
    static void abrirNavegador() {
        Assumptions.assumeTrue(sistemaNoAr(),
                "O sistema precisa estar rodando em " + URL + ". Rode a ClinicaApplication antes dos testes.");
        ChromeOptions opcoes = new ChromeOptions();
        if (Boolean.getBoolean("headless")) {
            opcoes.addArguments("--headless=new");
        }
        opcoes.addArguments("--window-size=1366,900", "--lang=pt-BR", "--no-sandbox",
                // sem as janelas do gerenciador de senhas ("Salvar senha?" / "Senha vazada"),
                // que travam o navegador porque as contas de teste usam a senha 123456
                "--disable-features=PasswordLeakDetection,PasswordManagerOnboarding,PasswordCheck",
                "--disable-save-password-bubble", "--no-default-browser-check", "--no-first-run");
        opcoes.setExperimentalOption("prefs", java.util.Map.of(
                "credentials_enable_service", false,
                "profile.password_manager_enabled", false,
                "profile.password_manager_leak_detection", false));
        String chrome = System.getProperty("chrome");
        if (chrome != null) {
            opcoes.setBinary(chrome);
        }
        navegador = new ChromeDriver(opcoes);
        espera = new WebDriverWait(navegador, Duration.ofSeconds(10));
    }

    @AfterAll
    static void fecharNavegador() {
        if (navegador != null) {
            navegador.quit();
            navegador = null;
        }
    }

    // ------------------------------------------------------------------
    // Ações básicas
    // ------------------------------------------------------------------

    /** Abre uma página do sistema, por exemplo abrir("/login"). */
    protected static void abrir(String caminho) {
        navegador.get(URL + caminho);
        pausa();
    }

    /** Faz login como um usuário (UC00 Autenticar usuário). */
    protected static void entrar(String login, String senha) {
        abrir("/sair");
        abrir("/login");
        digitar(By.id("login"), login);
        digitar(By.id("senha"), senha);
        clicarBotao("Entrar");
        // espera o sistema responder: ou saiu da tela de login, ou apareceu a mensagem de erro
        espera.until(d -> !"/login".equals(caminhoAtual()) || existe(By.cssSelector(".mensagem.erro")));
    }

    protected static void sair() {
        abrir("/sair");
    }

    /** Apaga o campo e digita o texto, como o usuário faria no teclado. */
    protected static void digitar(By campo, String texto) {
        WebElement elemento = espera.until(ExpectedConditions.visibilityOfElementLocated(campo));
        elemento.clear();
        elemento.sendKeys(texto);
        pausa();
    }

    /**
     * Preenche campos de data/hora (type="date" e "datetime-local").
     * O jeito de digitar nesses campos muda conforme o idioma do Windows,
     * então o teste coloca o valor direto pelo JavaScript da página.
     */
    protected static void definirValor(WebElement campo, String valor) {
        ((JavascriptExecutor) navegador).executeScript(
                "arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change'));", campo, valor);
        pausa();
    }

    protected static void definirValor(By campo, String valor) {
        definirValor(navegador.findElement(campo), valor);
    }

    /** Clica no botão que tem exatamente esse texto. */
    protected static void clicarBotao(String texto) {
        clicar(By.xpath("//button[normalize-space()='" + texto + "']"));
    }

    /** Clica no link (ou botão em forma de link) que tem exatamente esse texto. */
    protected static void clicarLink(String texto) {
        clicar(By.xpath("//a[normalize-space()='" + texto + "']"));
    }

    /**
     * Clica e espera a próxima página carregar. Sem essa espera, o teste
     * poderia conferir a tela antiga, porque o clique não espera o servidor responder.
     */
    protected static void clicar(By alvo) {
        WebElement elemento = espera.until(ExpectedConditions.elementToBeClickable(alvo));
        ((JavascriptExecutor) navegador).executeScript("arguments[0].scrollIntoView({block: 'center'});", elemento);
        boolean caixaDeMarcar = "checkbox".equals(elemento.getAttribute("type")) || "radio".equals(elemento.getAttribute("type"));
        WebElement paginaAntiga = navegador.findElement(By.tagName("html"));
        elemento.click();
        if (!caixaDeMarcar) {
            try {
                new WebDriverWait(navegador, Duration.ofSeconds(5)).until(ExpectedConditions.stalenessOf(paginaAntiga));
            } catch (TimeoutException e) {
                // o clique não trocou de página (por exemplo, o navegador barrou um campo obrigatório)
            }
        }
        pausa();
    }

    /** Linha de tabela que contém o texto (por exemplo, o nome da criança). */
    protected static WebElement linhaComTexto(String texto) {
        return espera.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//tr[td[contains(normalize-space(), '" + texto + "')]]")));
    }

    // ------------------------------------------------------------------
    // Conferências (o que o sistema respondeu)
    // ------------------------------------------------------------------

    /** Texto da caixa verde de sucesso. */
    protected static String mensagemSucesso() {
        return espera.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".mensagem.sucesso"))).getText();
    }

    /** Texto da caixa vermelha de erro. */
    protected static String mensagemErro() {
        return espera.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".mensagem.erro"))).getText();
    }

    /** Parte do endereço depois do servidor, por exemplo "/portal". */
    protected static String caminhoAtual() {
        return URI.create(navegador.getCurrentUrl()).getPath();
    }

    protected static boolean existe(By alvo) {
        return !navegador.findElements(alvo).isEmpty();
    }

    /** Salva um print da tela em target/evidencias-selenium (evidência do caso de teste). */
    protected static void evidencia(String nome) {
        try {
            Files.createDirectories(PASTA_EVIDENCIAS);
            File print = ((TakesScreenshot) navegador).getScreenshotAs(OutputType.FILE);
            Files.copy(print.toPath(), PASTA_EVIDENCIAS.resolve(nome + ".png"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.out.println("Não foi possível salvar a evidência " + nome + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Dados de teste
    // ------------------------------------------------------------------

    /** Um dia útil no futuro, dentro do horário da clínica (8h às 17h10). */
    protected static String diaUtilFuturo(int diasAFrente, int hora) {
        LocalDate dia = LocalDate.now().plusDays(diasAFrente);
        while (dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY) {
            dia = dia.plusDays(1);
        }
        return dia.atTime(hora, 0).format(DATA_HORA);
    }

    /** Um sábado no futuro: a clínica não atende, então "Há horário disponível?" deve ser "Não". */
    protected static String sabadoFuturo() {
        LocalDate dia = LocalDate.now().plusDays(7);
        while (dia.getDayOfWeek() != DayOfWeek.SATURDAY) {
            dia = dia.plusDays(1);
        }
        return LocalDateTime.of(dia, java.time.LocalTime.of(10, 0)).format(DATA_HORA);
    }

    protected static void pausa() {
        if (PAUSA_MS > 0) {
            try {
                Thread.sleep(PAUSA_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static boolean sistemaNoAr() {
        try {
            HttpURLConnection conexao = (HttpURLConnection) URI.create(URL + "/login").toURL().openConnection();
            conexao.setConnectTimeout(2000);
            conexao.setReadTimeout(5000);
            return conexao.getResponseCode() == 200;
        } catch (IOException e) {
            return false;
        }
    }
}
