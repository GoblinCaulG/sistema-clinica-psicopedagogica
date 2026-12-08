package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

import java.time.LocalDateTime;

/**
 * «entidade» Notificacao - Diagrama de Classes.
 * Associação: Responsavel 1 (recebe). UC21 Notificar responsável.
 */
@Entidade(tabela = "notificacao", chavePrimaria = "id")
public class Notificacao {

    public static final String AGENDAMENTO = "AGENDAMENTO";
    public static final String LEMBRETE_COBRANCA = "LEMBRETE_COBRANCA";
    public static final String RELATORIO = "RELATORIO";

    private int id;
    private String mensagem;
    private LocalDateTime dataEnvio;
    private boolean lida;
    private String tipo;
    private Responsavel responsavel;

    public Notificacao() {
    }

    public Notificacao(Responsavel responsavel, String tipo, String mensagem) {
        this.responsavel = responsavel;
        this.tipo = tipo;
        this.mensagem = mensagem;
    }

    public void enviar() {
        dataEnvio = LocalDateTime.now();
        lida = false;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getMensagem() { return mensagem; }
    public void setMensagem(String mensagem) { this.mensagem = mensagem; }
    public LocalDateTime getDataEnvio() { return dataEnvio; }
    public void setDataEnvio(LocalDateTime dataEnvio) { this.dataEnvio = dataEnvio; }
    public boolean isLida() { return lida; }
    public void setLida(boolean lida) { this.lida = lida; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Responsavel getResponsavel() { return responsavel; }
    public void setResponsavel(Responsavel responsavel) { this.responsavel = responsavel; }
}
