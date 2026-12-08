package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Contrato;
import br.edu.iftm.clinica.modelo.Crianca;
import br.edu.iftm.clinica.modelo.Financeiro;
import br.edu.iftm.clinica.modelo.Pagamento;
import br.edu.iftm.clinica.modelo.Responsavel;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** «dao» PagamentoDAO - CRUD da tabela pagamento. */
@Repository
public class PagamentoDAO {

    private static final String SELECT = "SELECT p.*, ct.valor_mensal AS ct_valor, ct.status AS ct_status, ct.id_responsavel, ct.id_crianca, "
            + "r.nome AS r_nome, r.email AS r_email, c.nome AS c_nome, f.nome AS f_nome "
            + "FROM pagamento p "
            + "JOIN contrato ct ON ct.id = p.id_contrato "
            + "JOIN responsavel r ON r.id = ct.id_responsavel "
            + "JOIN crianca c ON c.id = ct.id_crianca "
            + "LEFT JOIN funcionario f ON f.id = p.id_financeiro ";

    private final ConexaoBD conexaoBD;

    public PagamentoDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Pagamento p) {
        String sql = "INSERT INTO pagamento (valor, data_vencimento, data_pagamento, status, forma_pagamento, id_contrato, id_financeiro) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, p);
            ps.executeUpdate();
            p.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Pagamento buscarPorId(int id) {
        List<Pagamento> lista = consultar(SELECT + "WHERE p.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Pagamento> listar() {
        return consultar(SELECT + "ORDER BY p.data_vencimento DESC, p.id DESC");
    }

    public List<Pagamento> listarPorStatus(String status) {
        return consultar(SELECT + "WHERE p.status = ? ORDER BY p.data_vencimento", status);
    }

    public List<Pagamento> listarPorResponsavel(int idResponsavel) {
        return consultar(SELECT + "WHERE ct.id_responsavel = ? ORDER BY p.data_vencimento DESC", idResponsavel);
    }

    public List<Pagamento> listarPorContrato(int idContrato) {
        return consultar(SELECT + "WHERE p.id_contrato = ? ORDER BY p.data_vencimento DESC", idContrato);
    }

    /** UC18 Emitir relatório financeiro: cobranças com vencimento no período. */
    public List<Pagamento> listarPorPeriodo(LocalDate inicio, LocalDate fim) {
        return consultar(SELECT + "WHERE p.data_vencimento BETWEEN ? AND ? ORDER BY p.data_vencimento",
                Date.valueOf(inicio), Date.valueOf(fim));
    }

    /** Usado na decisão "Pagamento confirmado?" antes de confirmar o agendamento. */
    public boolean existeConfirmadoParaCrianca(int idCrianca) {
        String sql = "SELECT COUNT(*) FROM pagamento p JOIN contrato ct ON ct.id = p.id_contrato "
                   + "WHERE ct.id_crianca = ? AND ct.status = 'ATIVO' AND p.status = 'CONFIRMADO'";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idCrianca);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void atualizar(Pagamento p) {
        String sql = "UPDATE pagamento SET valor = ?, data_vencimento = ?, data_pagamento = ?, status = ?, forma_pagamento = ?, "
                   + "id_contrato = ?, id_financeiro = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, p);
            ps.setInt(8, p.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM pagamento WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private void preencher(PreparedStatement ps, Pagamento p) throws SQLException {
        ps.setDouble(1, p.getValor());
        ConexaoBD.setData(ps, 2, p.getDataVencimento());
        ConexaoBD.setData(ps, 3, p.getDataPagamento());
        ps.setString(4, p.getStatus());
        ps.setString(5, p.getFormaPagamento());
        ps.setInt(6, p.getContrato().getId());
        ConexaoBD.setIdOuNulo(ps, 7, p.getFinanceiro() == null ? 0 : p.getFinanceiro().getId());
    }

    private List<Pagamento> consultar(String sql, Object... parametros) {
        List<Pagamento> lista = new ArrayList<>();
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

    private Pagamento montar(ResultSet rs) throws SQLException {
        Pagamento p = new Pagamento();
        p.setId(rs.getInt("id"));
        p.setValor(rs.getDouble("valor"));
        p.setDataVencimento(ConexaoBD.getData(rs, "data_vencimento"));
        p.setDataPagamento(ConexaoBD.getData(rs, "data_pagamento"));
        p.setStatus(rs.getString("status"));
        p.setFormaPagamento(rs.getString("forma_pagamento"));

        Responsavel r = new Responsavel();
        r.setId(rs.getInt("id_responsavel"));
        r.setNome(rs.getString("r_nome"));
        r.setEmail(rs.getString("r_email"));
        Crianca cr = new Crianca();
        cr.setId(rs.getInt("id_crianca"));
        cr.setNome(rs.getString("c_nome"));
        cr.setResponsavel(r);
        Contrato ct = new Contrato();
        ct.setId(rs.getInt("id_contrato"));
        ct.setValorMensal(rs.getDouble("ct_valor"));
        ct.setStatus(rs.getString("ct_status"));
        ct.setResponsavel(r);
        ct.setCrianca(cr);
        ct.getPagamentos().add(p);
        p.setContrato(ct);

        int idFinanceiro = rs.getInt("id_financeiro");
        if (idFinanceiro > 0) {
            Financeiro f = new Financeiro();
            f.setId(idFinanceiro);
            f.setNome(rs.getString("f_nome"));
            p.setFinanceiro(f);
        }
        return p;
    }
}
