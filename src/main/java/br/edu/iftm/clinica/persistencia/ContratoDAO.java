package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Contrato;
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

/** «dao» ContratoDAO - CRUD da tabela contrato. */
@Repository
public class ContratoDAO {

    private static final String SELECT = "SELECT ct.*, r.nome AS r_nome, r.cpf AS r_cpf, r.endereco AS r_endereco, "
            + "r.email AS r_email, c.nome AS c_nome, c.data_nascimento AS c_nasc "
            + "FROM contrato ct JOIN responsavel r ON r.id = ct.id_responsavel JOIN crianca c ON c.id = ct.id_crianca ";

    private final ConexaoBD conexaoBD;

    public ContratoDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Contrato ct) {
        String sql = "INSERT INTO contrato (data_emissao, valor_mensal, aceito, status, id_responsavel, id_crianca) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, ct);
            ps.executeUpdate();
            ct.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Contrato buscarPorId(int id) {
        List<Contrato> lista = consultar(SELECT + "WHERE ct.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Contrato> listar() {
        return consultar(SELECT + "ORDER BY ct.data_emissao DESC, ct.id DESC");
    }

    public List<Contrato> listarPorStatus(String status) {
        return consultar(SELECT + "WHERE ct.status = ? ORDER BY ct.data_emissao DESC", status);
    }

    public List<Contrato> listarPorResponsavel(int idResponsavel) {
        return consultar(SELECT + "WHERE ct.id_responsavel = ? ORDER BY ct.data_emissao DESC", idResponsavel);
    }

    public List<Contrato> listarPorCrianca(int idCrianca) {
        return consultar(SELECT + "WHERE ct.id_crianca = ? ORDER BY ct.data_emissao DESC", idCrianca);
    }

    public void atualizar(Contrato ct) {
        String sql = "UPDATE contrato SET data_emissao = ?, valor_mensal = ?, aceito = ?, status = ?, id_responsavel = ?, id_crianca = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, ct);
            ps.setInt(7, ct.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM contrato WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private void preencher(PreparedStatement ps, Contrato ct) throws SQLException {
        ConexaoBD.setData(ps, 1, ct.getDataEmissao());
        ps.setDouble(2, ct.getValorMensal());
        ps.setBoolean(3, ct.isAceito());
        ps.setString(4, ct.getStatus());
        ps.setInt(5, ct.getResponsavel().getId());
        ps.setInt(6, ct.getCrianca().getId());
    }

    private List<Contrato> consultar(String sql, Object... parametros) {
        List<Contrato> lista = new ArrayList<>();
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

    private Contrato montar(ResultSet rs) throws SQLException {
        Contrato ct = new Contrato();
        ct.setId(rs.getInt("id"));
        ct.setDataEmissao(ConexaoBD.getData(rs, "data_emissao"));
        ct.setValorMensal(rs.getDouble("valor_mensal"));
        ct.setAceito(rs.getBoolean("aceito"));
        ct.setStatus(rs.getString("status"));
        Responsavel r = new Responsavel();
        r.setId(rs.getInt("id_responsavel"));
        r.setNome(rs.getString("r_nome"));
        r.setCpf(rs.getString("r_cpf"));
        r.setEndereco(rs.getString("r_endereco"));
        r.setEmail(rs.getString("r_email"));
        ct.setResponsavel(r);
        Crianca cr = new Crianca();
        cr.setId(rs.getInt("id_crianca"));
        cr.setNome(rs.getString("c_nome"));
        cr.setDataNascimento(ConexaoBD.getData(rs, "c_nasc"));
        cr.setResponsavel(r);
        ct.setCrianca(cr);
        return ct;
    }
}
