# Sistema de Gestão para Clínica de Atendimento Psicopedagógico a Crianças Autistas

TCD de Engenharia de Software 3 (IFTM Campus Patrocínio), de Carlos Eduardo Ferreira Sales.

Usa **Java 17+ e Spring Boot 3**, **PostgreSQL**, telas em **HTML/Thymeleaf** com o visual do site NeuroPsico e
jogos didáticos em **JavaScript**.

---

## 1. O que instalar

1. **IntelliJ IDEA**. Recomendo o Ultimate, que é grátis com a licença de estudante, mas o Community também funciona.
2. **JDK 17 ou 21**. O IntelliJ baixa sozinho em *File > Project Structure > SDK > Download JDK*.
3. **PostgreSQL 14 ou mais novo**, junto com o pgAdmin. Na instalação, anote a senha do usuário `postgres`.

## 2. Criar o banco

No pgAdmin, em *Query Tool*, rode:

```sql
CREATE DATABASE clinica_db;
```

Não precisa criar as tabelas, porque o sistema cria as 12 tabelas e os dados de exemplo sozinho ao iniciar.
Se quiser criar tudo na mão, o script completo está em `banco/clinica_db.sql`.

## 3. Abrir e rodar no IntelliJ

1. *File > Open*, escolha a pasta `clinica` e marque *Trust Project*. O IntelliJ reconhece o `pom.xml` e baixa as dependências pelo Maven.
2. Na pasta `src/main/resources`, faça uma cópia do arquivo `application.properties.example` com o nome
   `application.properties` e coloque a senha do seu PostgreSQL:
   ```properties
   spring.datasource.username=postgres
   spring.datasource.password=COLOQUE_SUA_SENHA_AQUI
   ```
   O `application.properties` não vai para o GitHub (está no `.gitignore`), para a senha do banco não ficar pública.
3. Abra `src/main/java/br/edu/iftm/clinica/ClinicaApplication.java` e clique no ▶ verde ao lado de `main`.
4. Abra no navegador: **http://localhost:8085**

### Contas de exemplo (senha `123456`)

| Login | Perfil | O que faz |
|---|---|---|
| `maria` | Responsável | Mãe do Lucas: portal, contrato, pagamento, relatórios |
| `secretaria` | Secretaria | Agenda, cadastro, contrato digital, confirmação |
| `ana` | Psicopedagoga | Sessões, jogos digitais, relatório de evolução, catálogo |
| `financeiro` | Financeiro | Cobrança, validação de pagamento, lembrete, relatório financeiro |

Esses dados reproduzem o **Diagrama de Objetos** (maria, lucas, contrato01, pag01, ag01, sessao01, ana, jogo01, rel01, modelo01).
Para testar o processo inteiro, clique em **Solicitar atendimento** na página inicial e crie um responsável novo.

### Pagamento (gateway simulado)
- **PIX**: aprova na hora.
- **Cartão**: aprova se o número for válido, por exemplo `4111 1111 1111 1111`. O número não é guardado.
- **Boleto**: não aprova na hora. Quando o financeiro valida, cai em "Pagamento confirmado? **não**" e o lembrete de cobrança é enviado.

## Testes automatizados

O JUnit 5 (testes de unidade) e o Selenium WebDriver (testes de sistema) já estão no `pom.xml`, então o Maven baixa
os dois sozinho. Só é preciso ter o **Google Chrome** instalado; o Selenium Manager baixa o ChromeDriver na primeira execução.

| Testes | Pasta | Precisa do sistema rodando? |
|---|---|---|
| 21 de unidade (JUnit 5), CTU01 a CTU21 | `src/test/java/br/edu/iftm/clinica/modelo` | Não |
| 25 de sistema (Selenium), CT01 a CT25 | `src/test/java/br/edu/iftm/clinica/selenium` | Sim (se não estiver, são pulados) |
| Desempenho (JMeter), CTD01 | `src/test/jmeter/desempenho-clinica.jmx` | Sim |

Para rodar tudo no IntelliJ: painel **Maven** › clinica › Lifecycle › **test** (duplo clique). Resultado esperado:
`Tests run: 46, Failures: 0` e `BUILD SUCCESS`. Os prints de cada teste ficam em `target/evidencias-selenium`.
Para ver o robô mais devagar, use `-Dpausa=800` nas *VM options* da configuração de execução.

---

## 4. Como o código segue os diagramas

### Diagrama de Pacotes → pastas
| Pacote | Pasta | Conteúdo |
|---|---|---|
| `visao` | `src/main/resources/templates/visao` | telas «boundary»: PortalResponsavel, TelaAgendamento, TelaCadastro, TelaFinanceiro, TelaSessao, TelaRelatorio |
| `controle` | `br/edu/iftm/clinica/controle` | «controlador»: Agendamento, Cadastro, Pagamento, Sessao, Relatorio, Login e Portal |
| `modelo` | `br/edu/iftm/clinica/modelo` | «entidade»: as classes do Diagrama de Classes, **com as regras de negócio (BO)** |
| `persistencia` | `br/edu/iftm/clinica/persistencia` | «dao»: `ConexaoBD.getConexao()` e um DAO por tabela com `inserir`, `buscarPorId`, `listar`, `atualizar` e `excluir`, em SQL (JDBC) |
| `servicos` | `br/edu/iftm/clinica/servicos` | «servicoAutomatico»: `NotificacaoService.enviarNotificacao()` e `GatewayPagamentoService.processarPagamento()` |
| `PerfilClinica` | `br/edu/iftm/clinica/perfil` | estereótipos do Diagrama de Perfil como anotações Java: `@Entidade`, `@Controlador`, `@ServicoAutomatico` e `@DadoSensivel` |

### Diagrama de Classes → `modelo`
As operações do diagrama existem com o mesmo nome. Alguns exemplos:
- `Secretaria.cadastrarCrianca()`, `agendarSessao()` e `gerarContrato()`
- `Psicopedagoga.iniciarSessao()`
- `Financeiro.gerarCobranca()`, `validarPagamento()` e `enviarLembrete()`
- `Responsavel.solicitarAtendimento()`, `aceitarContrato()` e `efetuarPagamento()`
- `Contrato.gerar()` e `aceitar()`; `Pagamento.confirmar()` e `gerarLembrete()`; `Agendamento.confirmar()`, `cancelar()` e `remarcar()`
- `Sessao.iniciar()` e `encerrar()`; `JogoDigital.executar()`; `ModeloRelatorio.gerarRelatorio()`; `Notificacao.enviar()`
- `RelatorioEvolucao.abrirModeloPadrao()`, `preencherCampos()`, `salvarRascunho()`, `finalizar()`, `publicar()` e `registrarVisualizacao()`

### Diagrama de Estados → `RelatorioEvolucao`
Não Iniciado → `encerrarSessao / abrirModeloPadrao()` → Em Elaboração (`salvarRascunho / preencherCampos(valores)`) →
`finalizar [relatório completo]` → Finalizado (entrada: `armazenarNoHistorico()`; `reabrirParaCorrecao` volta) →
`after(30 s) / publicar()` → Disponível (entrada: `enviarNotificacao()`) → `acessarRelatorio / registrarVisualizacao()` →
Visualizado (entrada: `registrarAcessoNoHistorico()`).

Depois de finalizado, o relatório fica **30 segundos** no estado Finalizado. Nesse tempo a psicopedagoga pode clicar em
**Reabrir para correção**. Passado esse tempo, o `RelatorioController.publicarAutomaticamente()` («servicoAutomatico»,
agendado a cada 5 s) publica o relatório e notifica o responsável, sempre em menos de 1 minuto (Diagrama de Tempo e RNF04).

### Diagrama de Sequência → `RelatorioController`
As lifelines do diagrama são `:Psicopedagogia`, `:RelatorioController`, `relatorio:RelatorioEvolucao`, `:NotificacaoService`
e `:Responsável`. Os métodos seguem a numeração das mensagens: 1 `abrirModeloRelatorio`, 2 `salvarRascunho`
(2.1 `preencherCampos`, 2.2 `salvarRascunho`), 3 `finalizarRelatorio` (3.1 `preencherCampos`, 3.2 `finalizar`,
3.3 `armazenarNoHistorico`), 4 `publicarAutomaticamente` (4.1 `publicar`, 4.2 `enviarNotificacao`,
4.2.1 `notificarRelatorioDisponivel`) e 5 `acessarRelatorio` (5.1 `registrarVisualizacao`, 5.2 `registrarAcessoNoHistorico`).

### Diagrama de Atividades TO-BE → telas
1. Solicitar atendimento.
2. Consultar agenda e responder a **Há horário disponível?** Se não, propor novo horário (o responsável é avisado) e voltar a consultar.
3. Cadastrar criança e responsável.
4. Gerar contrato digital.
5. Aceitar contrato digital.
6. Gerar cobrança.
7. Efetuar pagamento online.
8. Validar pagamento e responder a **Pagamento confirmado?** Se não, enviar lembrete e voltar ao pagamento.
9. Confirmar agendamento e notificar.
10. Iniciar sessão.
11. Aplicar jogos digitais e jogos físicos, em paralelo (fork/join).
12. Preencher relatório pelo modelo padrão e responder a **Relatório completo?** Se não, salvar rascunho e revisar.
13. Finalizar relatório.
14. Disponibilizar e notificar.
15. Acessar o relatório no sistema.

### Casos de Uso → rotas
| UC | Rota |
|---|---|
| UC00 Autenticar usuário | `/login` |
| UC01 Solicitar atendimento | `/agendamento/solicitar` |
| UC02 Manter cadastro | `/cadastro`, `/cadastro/crianca/...` |
| UC03 Agendar sessão / UC04 Propor novo horário | `/agendamento`, `/agendamento/nova`, `/agendamento/{id}/propor-horario` |
| UC05 Gerar contrato / UC06 Aceitar contrato | `/cadastro/contrato/novo`, `/cadastro/contrato/{id}/aceitar` |
| UC07 Gerar cobrança / UC09 Validar / UC10 Lembrete | `/pagamento`, `/pagamento/cobranca`, `/pagamento/{id}/validar` |
| UC08 Efetuar pagamento online | `/pagamento/{id}/pagar` |
| UC11 Confirmar agendamento (+UC21) | `/agendamento/{id}/confirmar` |
| UC12 Registrar sessão / UC13 Jogos digitais | `/sessao`, `/sessao/iniciar/{id}`, `/sessao/{id}/jogo/{jogo}` |
| UC14 Elaborar / UC15 Rascunho / UC19 Finalizar (+UC21) | `/relatorio/sessao/{id}`, `/relatorio/{id}/rascunho`, `/relatorio/{id}/finalizar` |
| UC16 Acessar relatório / UC17 Histórico | `/relatorio/{id}`, `/relatorio/historico` |
| UC18 Relatório financeiro | `/pagamento/relatorio` |
| UC20 Catálogo de jogos | `/sessao/jogos` |
| UC21 Notificar responsável | `NotificacaoService` (portal + Serviço de Mensagens simulado no log) |

### Requisitos não funcionais
| RNF | Como foi atendido |
|---|---|
| RNF01 LGPD | Senhas com BCrypt; CPF mascarado; diagnóstico visível só para quem atende |
| RNF02 Acessibilidade | Layout responsivo |
| RNF04 Desempenho | Publicação e notificação automáticas em até 35 segundos após a finalização (menos de 1 minuto) |
| RNF07 Auditabilidade | Registros `[auditoria]` no log |
