package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Crianca;
import br.edu.iftm.clinica.modelo.Responsavel;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» CriancaDAO - CRUD da tabela crianca (com o responsável vinculado). */
@Repository
public class CriancaDAO {

    private static final String SELECT = "SELECT c.*, r.nome AS r_nome, r.telefone AS r_telefone, r.email AS r_email "
            + "FROM crianca c JOIN responsavel r ON r.id = c.id_responsavel ";

    private final ConexaoBD conexaoBD;

    public CriancaDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Crianca cr) {
        String sql = "INSERT INTO crianca (nome, data_nascimento, diagnostico, observacoes, id_responsavel) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, cr);
            ps.executeUpdate();
            cr.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Crianca buscarPorId(int id) {
        List<Crianca> lista = consultar(SELECT + "WHERE c.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Crianca> listar() {
        return consultar(SELECT + "ORDER BY c.nome");
    }

    public List<Crianca> listarPorResponsavel(int idResponsavel) {
        return consultar(SELECT + "WHERE c.id_responsavel = ? ORDER BY c.nome", idResponsavel);
    }

    public void atualizar(Crianca cr) {
        String sql = "UPDATE crianca SET nome = ?, data_nascimento = ?, diagnostico = ?, observacoes = ?, id_responsavel = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, cr);
            ps.setInt(6, cr.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM crianca WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Não é possível excluir: a criança possui agendamentos ou contratos registrados.", e);
        }
    }

    private void preencher(PreparedStatement ps, Crianca cr) throws SQLException {
        ps.setString(1, cr.getNome());
        ConexaoBD.setData(ps, 2, cr.getDataNascimento());
        ps.setString(3, cr.getDiagnostico());
        ps.setString(4, cr.getObservacoes());
        ps.setInt(5, cr.getResponsavel().getId());
    }

    private List<Crianca> consultar(String sql, Object... parametros) {
        List<Crianca> lista = new ArrayList<>();
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(montar(rs));
                }
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
        return lista;
    }

    private Crianca montar(ResultSet rs) throws SQLException {
        Crianca cr = new Crianca();
        cr.setId(rs.getInt("id"));
        cr.setNome(rs.getString("nome"));
        cr.setDataNascimento(ConexaoBD.getData(rs, "data_nascimento"));
        cr.setDiagnostico(rs.getString("diagnostico"));
        cr.setObservacoes(rs.getString("observacoes"));
        Responsavel r = new Responsavel();
        r.setId(rs.getInt("id_responsavel"));
        r.setNome(rs.getString("r_nome"));
        r.setTelefone(rs.getString("r_telefone"));
        r.setEmail(rs.getString("r_email"));
        cr.setResponsavel(r);
        return cr;
    }
}
