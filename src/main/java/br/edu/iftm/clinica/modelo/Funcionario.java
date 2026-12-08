package br.edu.iftm.clinica.modelo;

import br.edu.iftm.clinica.perfil.Entidade;

/**
 * «entidade» Funcionario (abstrata) - Diagrama de Classes.
 * Especializada em Secretaria, Psicopedagoga e Financeiro (campo cargo).
 */
@Entidade(tabela = "funcionario", chavePrimaria = "id")
public abstract class Funcionario extends Pessoa {

    public static final String SECRETARIA = "SECRETARIA";
    public static final String PSICOPEDAGOGA = "PSICOPEDAGOGA";
    public static final String FINANCEIRO = "FINANCEIRO";

    private String cargo;

    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
}
