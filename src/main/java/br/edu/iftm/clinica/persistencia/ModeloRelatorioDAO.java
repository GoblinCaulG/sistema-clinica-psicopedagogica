package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.ModeloRelatorio;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» ModeloRelatorioDAO - CRUD da tabela modelo_relatorio. */
@Repository
public class ModeloRelatorioDAO {

    private final ConexaoBD conexaoBD;

    public ModeloRelatorioDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(ModeloRelatorio m) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("INSERT INTO modelo_relatorio (nome, campos) VALUES (?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, m.getNome());
            ps.setString(2, m.getCampos());
            ps.executeUpdate();
            m.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public ModeloRelatorio buscarPorId(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM modelo_relatorio WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    /** Modelo padrão usado nos novos relatórios (o primeiro cadastrado). */
    public ModeloRelatorio buscarPadrao() {
        List<ModeloRelatorio> lista = listar();
        if (lista.isEmpty()) {
            throw new IllegalStateException("Nenhum modelo de relatório cadastrado.");
        }
        return lista.get(0);
    }

    public List<ModeloRelatorio> listar() {
        List<ModeloRelatorio> lista = new ArrayList<>();
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM modelo_relatorio ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(montar(rs));
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
        return lista;
    }

    public void atualizar(ModeloRelatorio m) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("UPDATE modelo_relatorio SET nome = ?, campos = ? WHERE id = ?")) {
            ps.setString(1, m.getNome());
            ps.setString(2, m.getCampos());
            ps.setInt(3, m.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM modelo_relatorio WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private ModeloRelatorio montar(ResultSet rs) throws SQLException {
        ModeloRelatorio m = new ModeloRelatorio();
        m.setId(rs.getInt("id"));
        m.setNome(rs.getString("nome"));
        m.setCampos(rs.getString("campos"));
        return m;
    }
}
