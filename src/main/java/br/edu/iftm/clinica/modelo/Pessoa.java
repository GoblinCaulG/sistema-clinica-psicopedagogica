package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.DadoSensivel;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Pessoa (abstrata) - Diagrama de Classes.
 * Superclasse de Responsavel e Funcionario. Não tem tabela própria (os dados ficam nas tabelas
 * responsavel e funcionario), por isso não recebe o estereótipo «entidade», cuja restrição exige uma tabela. Concentra os dados de acesso
 * (login, senha e autenticar()), usados por responsáveis e funcionários (UC00).
 */
public abstract class Pessoa {

    private int id;
    private String nome;
    @DadoSensivel(nivelProtecao = "ALTO", baseLegalLGPD = "Art. 7º, V - execução de contrato")
    private String cpf;
    private String telefone;
    private String email;
    private String login;
    private String senha; // armazenada criptografada com BCrypt (RNF01)

    public String getNome() {
        return nome;
    }

    /** UC00 Autenticar usuário: compara a senha informada com a senha criptografada. */
    public boolean autenticar(String senhaInformada) {
        if (senha == null || senhaInformada == null || senhaInformada.isEmpty()) {
            return false;
        }
        try {
            return BCrypt.checkpw(senhaInformada, senha);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** CPF é «dadoSensivel»: nas listagens só aparecem os dois últimos dígitos. */
    public String getCpfMascarado() {
        if (cpf == null || cpf.length() < 2) {
            return "";
        }
        return "***.***.***-" + cpf.substring(cpf.length() - 2);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public void setNome(String nome) { this.nome = nome; }
    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }
    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
}
