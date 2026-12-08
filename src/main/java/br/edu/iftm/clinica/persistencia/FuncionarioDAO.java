package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Financeiro;
import br.edu.iftm.clinica.modelo.Funcionario;
import br.edu.iftm.clinica.modelo.Psicopedagoga;
import br.edu.iftm.clinica.modelo.Secretaria;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * «dao» FuncionarioDAO - CRUD da tabela funcionario
 * (Secretaria, Psicopedagoga e Financeiro, diferenciados pelo cargo).
 */
@Repository
public class FuncionarioDAO {

    private final ConexaoBD conexaoBD;

    public FuncionarioDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Funcionario f) {
        String sql = "INSERT INTO funcionario (nome, cpf, telefone, email, login, senha, cargo, registro_profissional) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, f);
            ps.executeUpdate();
            f.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Funcionario buscarPorId(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM funcionario WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Funcionario buscarPorLogin(String login) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM funcionario WHERE LOWER(login) = LOWER(?)")) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public List<Funcionario> listar() {
        List<Funcionario> lista = new ArrayList<>();
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM funcionario ORDER BY cargo, nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
        return lista;
    }

    public void atualizar(Funcionario f) {
        String sql = "UPDATE funcionario SET nome = ?, cpf = ?, telefone = ?, email = ?, login = ?, senha = ?, "
                   + "cargo = ?, registro_profissional = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, f);
            ps.setInt(9, f.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM funcionario WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private void preencher(PreparedStatement ps, Funcionario f) throws SQLException {
        ps.setString(1, f.getNome());
        ps.setString(2, ResponsavelDAO.vazioParaNulo(f.getCpf()));
        ps.setString(3, f.getTelefone());
        ps.setString(4, f.getEmail());
        ps.setString(5, f.getLogin());
        ps.setString(6, f.getSenha());
        ps.setString(7, f.getCargo());
        ps.setString(8, f instanceof Psicopedagoga p ? p.getRegistroProfissional() : null);
    }

    private Funcionario montar(ResultSet rs) throws SQLException {
        String cargo = rs.getString("cargo");
        Funcionario f;
        if (Funcionario.PSICOPEDAGOGA.equals(cargo)) {
            Psicopedagoga p = new Psicopedagoga();
            p.setRegistroProfissional(rs.getString("registro_profissional"));
            f = p;
        } else if (Funcionario.FINANCEIRO.equals(cargo)) {
            f = new Financeiro();
        } else {
            f = new Secretaria();
        }
        f.setId(rs.getInt("id"));
        f.setNome(rs.getString("nome"));
        f.setCpf(rs.getString("cpf"));
        f.setTelefone(rs.getString("telefone"));
        f.setEmail(rs.getString("email"));
        f.setLogin(rs.getString("login"));
        f.setSenha(rs.getString("senha"));
        f.setCargo(cargo);
        return f;
    }
}
