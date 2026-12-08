package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.JogoDigital;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» JogoDigitalDAO - CRUD do catálogo de jogos digitais (UC20). */
@Repository
public class JogoDigitalDAO {

    private final ConexaoBD conexaoBD;

    public JogoDigitalDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(JogoDigital j) {
        String sql = "INSERT INTO jogo_digital (nome, habilidade_trabalhada, faixa_etaria) VALUES (?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, j.getNome());
            ps.setString(2, j.getHabilidadeTrabalhada());
            ps.setString(3, j.getFaixaEtaria());
            ps.executeUpdate();
            j.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public JogoDigital buscarPorId(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM jogo_digital WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public List<JogoDigital> listar() {
        List<JogoDigital> lista = new ArrayList<>();
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM jogo_digital ORDER BY nome");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
        return lista;
    }

    public void atualizar(JogoDigital j) {
        String sql = "UPDATE jogo_digital SET nome = ?, habilidade_trabalhada = ?, faixa_etaria = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, j.getNome());
            ps.setString(2, j.getHabilidadeTrabalhada());
            ps.setString(3, j.getFaixaEtaria());
            ps.setInt(4, j.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM jogo_digital WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Não é possível excluir: o jogo já foi aplicado em sessões.", e);
        }
    }

    private JogoDigital montar(ResultSet rs) throws SQLException {
        JogoDigital j = new JogoDigital();
        j.setId(rs.getInt("id"));
        j.setNome(rs.getString("nome"));
        j.setHabilidadeTrabalhada(rs.getString("habilidade_trabalhada"));
        j.setFaixaEtaria(rs.getString("faixa_etaria"));
        return j;
    }
}
