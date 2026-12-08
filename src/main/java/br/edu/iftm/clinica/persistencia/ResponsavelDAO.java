package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Responsavel;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» ResponsavelDAO - CRUD da tabela responsavel. */
@Repository
public class ResponsavelDAO {

    private final ConexaoBD conexaoBD;

    public ResponsavelDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Responsavel r) {
        String sql = "INSERT INTO responsavel (nome, cpf, telefone, email, login, senha, parentesco, endereco) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, r);
            ps.executeUpdate();
            r.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Responsavel buscarPorId(int id) {
        return buscarUm("SELECT * FROM responsavel WHERE id = ?", id);
    }

    public Responsavel buscarPorLogin(String login) {
        String sql = "SELECT * FROM responsavel WHERE LOWER(login) = LOWER(?)";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    /** O CPF já pertence a outro responsável? (o CPF é único no banco - DEF01) */
    public boolean cpfEmUso(String cpf, int idIgnorar) {
        String sql = "SELECT COUNT(*) FROM responsavel WHERE cpf = ? AND id <> ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, cpf);
            ps.setInt(2, idIgnorar);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public List<Responsavel> listar() {
        List<Responsavel> lista = new ArrayList<>();
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM responsavel ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
        return lista;
    }

    public void atualizar(Responsavel r) {
        String sql = "UPDATE responsavel SET nome = ?, cpf = ?, telefone = ?, email = ?, login = ?, senha = ?, "
                   + "parentesco = ?, endereco = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, r);
            ps.setInt(9, r.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM responsavel WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private Responsavel buscarUm(String sql, int id) {
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private void preencher(PreparedStatement ps, Responsavel r) throws SQLException {
        ps.setString(1, r.getNome());
        ps.setString(2, vazioParaNulo(r.getCpf()));
        ps.setString(3, r.getTelefone());
        ps.setString(4, r.getEmail());
        ps.setString(5, r.getLogin());
        ps.setString(6, r.getSenha());
        ps.setString(7, r.getParentesco());
        ps.setString(8, r.getEndereco());
    }

    static String vazioParaNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private Responsavel montar(ResultSet rs) throws SQLException {
        Responsavel r = new Responsavel();
        r.setId(rs.getInt("id"));
        r.setNome(rs.getString("nome"));
        r.setCpf(rs.getString("cpf"));
        r.setTelefone(rs.getString("telefone"));
        r.setEmail(rs.getString("email"));
        r.setLogin(rs.getString("login"));
        r.setSenha(rs.getString("senha"));
        r.setParentesco(rs.getString("parentesco"));
        r.setEndereco(rs.getString("endereco"));
        return r;
    }
}
