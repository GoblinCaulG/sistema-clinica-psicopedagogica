package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;
import br.edu.iftm.clinica.perfil.ServicoAutomatico;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * «entidade» RelatorioEvolucao - Diagrama de Classes.
 * Associações: Sessao 1 (produz, composição), ModeloRelatorio 1 (padroniza).
 *
 * Ciclo de vida igual ao Diagrama de Estados - Relatório de Evolução (evento [guarda] / ação):
 * Não Iniciado --encerrarSessao / abrirModeloPadrao()--> Em Elaboração (do / elaborar relatório pelo modelo padrão)
 * Em Elaboração --salvarRascunho / preencherCampos(valores)--> Em Elaboração
 * Em Elaboração --finalizar [relatório completo]--> Finalizado (entry / armazenarNoHistorico())
 * Finalizado --reabrirParaCorrecao--> Em Elaboração
 * Finalizado --after(30 s) / publicar()--> Disponível (entry / enviarNotificacao())
 * Disponível --acessarRelatorio / registrarVisualizacao()--> Visualizado (entry / registrarAcessoNoHistorico())
 */
@Entidade(tabela = "relatorio_evolucao", chavePrimaria = "id")
public class RelatorioEvolucao {

    private static final String MARCA_CAMPO = "### ";

    private int id;
    private LocalDateTime dataCriacao;
    private String conteudo;
    private StatusRelatorio status;
    private LocalDateTime dataVisualizacao;
    private Sessao sessao;
    private ModeloRelatorio modelo;

    /** Transição "encerrarSessao / abrirModeloPadrao()": Não Iniciado -> Em Elaboração. */
    public void abrirModeloPadrao() {
        if (status != StatusRelatorio.NAO_INICIADO) {
            return;
        }
        if (conteudo == null || conteudo.isBlank()) {
            preencherCampos(new LinkedHashMap<>());
        }
        status = StatusRelatorio.EM_ELABORACAO;
    }

    /** UC15 Salvar rascunho do relatório: autotransição "salvarRascunho / preencherCampos(valores)" em Em Elaboração. */
    public void salvarRascunho() {
        if (status != StatusRelatorio.EM_ELABORACAO) {
            throw new IllegalStateException("O relatório só pode ser salvo como rascunho enquanto está em elaboração.");
        }
    }

    /** Finalizar [relatório completo]: Em Elaboração -> Finalizado. */
    public void finalizar() {
        if (status != StatusRelatorio.EM_ELABORACAO) {
            throw new IllegalStateException("O relatório não está em elaboração.");
        }
        if (!isCompleto()) {
            throw new IllegalStateException("Relatório incompleto: preencha todos os campos do modelo ou salve como rascunho e revise.");
        }
        status = StatusRelatorio.FINALIZADO;
    }

    /** Transição "reabrirParaCorrecao": Finalizado -> Em Elaboração (antes da publicação automática). */
    public void reabrirParaCorrecao() {
        if (status != StatusRelatorio.FINALIZADO) {
            throw new IllegalStateException("Só é possível reabrir um relatório finalizado que ainda não foi publicado.");
        }
        status = StatusRelatorio.EM_ELABORACAO;
    }

    /**
     * Transição "after(30 s) / publicar()": Finalizado -> Disponível. Cria a notificação do responsável,
     * enviada na entrada do estado Disponível (entry / enviarNotificacao(); UC19 inclui UC21).
     * Restrição {d < 1 min} do Diagrama de Tempo.
     */
    @ServicoAutomatico(gatilho = "relatório finalizado", tempoMaximoSeg = 60)
    public void publicar() {
        if (status != StatusRelatorio.FINALIZADO) {
            throw new IllegalStateException("Somente relatórios finalizados podem ser publicados.");
        }
        status = StatusRelatorio.DISPONIVEL;
        Crianca crianca = sessao.getAgendamento().getCrianca();
        Responsavel responsavel = crianca.getResponsavel();
        String data = sessao.getDataHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        responsavel.getNotificacoes().add(new Notificacao(responsavel, Notificacao.RELATORIO,
                "O relatório de evolução de " + crianca.getNome() + " da sessão de " + data + " está disponível no sistema."));
    }

    /** Transição "acessarRelatorio / registrarVisualizacao()": Disponível -> Visualizado. */
    public void registrarVisualizacao() {
        if (status == StatusRelatorio.VISUALIZADO) {
            return;
        }
        if (status != StatusRelatorio.DISPONIVEL) {
            throw new IllegalStateException("Este relatório ainda não está disponível.");
        }
        status = StatusRelatorio.VISUALIZADO;
        dataVisualizacao = LocalDateTime.now();
    }

    /** Monta o conteúdo a partir dos campos do modelo padrão. */
    public void preencherCampos(Map<String, String> valores) {
        if (status != null && status != StatusRelatorio.NAO_INICIADO && status != StatusRelatorio.EM_ELABORACAO) {
            throw new IllegalStateException("O relatório não pode mais ser alterado.");
        }
        StringBuilder texto = new StringBuilder();
        for (String campo : modelo.getListaCampos()) {
            String valor = valores.getOrDefault(campo, "");
            texto.append(MARCA_CAMPO).append(campo).append('\n')
                 .append(valor == null ? "" : valor.trim()).append("\n\n");
        }
        conteudo = texto.toString();
    }

    /** Valores de cada campo do modelo, na ordem do modelo. */
    public Map<String, String> getValores() {
        Map<String, String> valores = new LinkedHashMap<>();
        if (modelo != null) {
            for (String campo : modelo.getListaCampos()) {
                valores.put(campo, "");
            }
        }
        if (conteudo == null) {
            return valores;
        }
        String campoAtual = null;
        StringBuilder valor = new StringBuilder();
        for (String linha : conteudo.split("\n", -1)) {
            if (linha.startsWith(MARCA_CAMPO)) {
                if (campoAtual != null) {
                    valores.put(campoAtual, valor.toString().trim());
                }
                campoAtual = linha.substring(MARCA_CAMPO.length()).trim();
                valor.setLength(0);
            } else if (campoAtual != null) {
                valor.append(linha).append('\n');
            }
        }
        if (campoAtual != null) {
            valores.put(campoAtual, valor.toString().trim());
        }
        return valores;
    }

    /** Guarda "relatório completo": todos os campos do modelo preenchidos. */
    public boolean isCompleto() {
        Map<String, String> valores = getValores();
        if (valores.isEmpty()) {
            return false;
        }
        for (String valor : valores.values()) {
            if (valor == null || valor.isBlank()) {
                return false;
            }
        }
        return true;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public String getConteudo() { return conteudo; }
    public void setConteudo(String conteudo) { this.conteudo = conteudo; }
    public StatusRelatorio getStatus() { return status; }
    public void setStatus(StatusRelatorio status) { this.status = status; }
    public LocalDateTime getDataVisualizacao() { return dataVisualizacao; }
    public void setDataVisualizacao(LocalDateTime dataVisualizacao) { this.dataVisualizacao = dataVisualizacao; }
    public Sessao getSessao() { return sessao; }
    public void setSessao(Sessao sessao) { this.sessao = sessao; }
    public ModeloRelatorio getModelo() { return modelo; }
    public void setModelo(ModeloRelatorio modelo) { this.modelo = modelo; }
}
