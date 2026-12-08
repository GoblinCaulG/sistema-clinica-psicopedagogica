package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Agendamento;
import br.edu.iftm.clinica.modelo.Crianca;
import br.edu.iftm.clinica.modelo.Psicopedagoga;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.modelo.Sessao;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» SessaoDAO - CRUD da tabela sessao. */
@Repository
public class SessaoDAO {

    private static final String SELECT = "SELECT s.*, a.data_hora AS a_data_hora, a.status AS a_status, a.id_crianca, "
            + "c.nome AS c_nome, c.data_nascimento AS c_nasc, c.diagnostico AS c_diag, c.id_responsavel, r.nome AS r_nome, "
            + "f.nome AS f_nome, f.registro_profissional AS f_registro "
            + "FROM sessao s "
            + "JOIN agendamento a ON a.id = s.id_agendamento "
            + "JOIN crianca c ON c.id = a.id_crianca "
            + "JOIN responsavel r ON r.id = c.id_responsavel "
            + "JOIN funcionario f ON f.id = s.id_psicopedagoga ";

    private final ConexaoBD conexaoBD;

    public SessaoDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Sessao s) {
        String sql = "INSERT INTO sessao (data_hora, duracao_min, status, id_agendamento, id_psicopedagoga) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, s);
            ps.executeUpdate();
            s.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Sessao buscarPorId(int id) {
        List<Sessao> lista = consultar(SELECT + "WHERE s.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Sessao> listar() {
        return consultar(SELECT + "ORDER BY s.data_hora DESC");
    }

    public List<Sessao> listarPorPsicopedagoga(int idPsicopedagoga) {
        return consultar(SELECT + "WHERE s.id_psicopedagoga = ? ORDER BY s.data_hora DESC", idPsicopedagoga);
    }

    /** UC17 Consultar histórico de atendimentos: sessões encerradas das crianças do responsável. */
    public List<Sessao> listarEncerradasPorResponsavel(int idResponsavel) {
        return consultar(SELECT + "WHERE c.id_responsavel = ? AND s.status = 'ENCERRADA' ORDER BY s.data_hora DESC", idResponsavel);
    }

    public void atualizar(Sessao s) {
        String sql = "UPDATE sessao SET data_hora = ?, duracao_min = ?, status = ?, id_agendamento = ?, id_psicopedagoga = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, s);
            ps.setInt(6, s.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM sessao WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private void preencher(PreparedStatement ps, Sessao s) throws SQLException {
        ConexaoBD.setDataHora(ps, 1, s.getDataHora());
        ps.setInt(2, s.getDuracaoMin());
        ps.setString(3, s.getStatus());
        ps.setInt(4, s.getAgendamento().getId());
        ps.setInt(5, s.getPsicopedagoga().getId());
    }

    private List<Sessao> consultar(String sql, Object... parametros) {
        List<Sessao> lista = new ArrayList<>();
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

    private Sessao montar(ResultSet rs) throws SQLException {
        Sessao s = new Sessao();
        s.setId(rs.getInt("id"));
        s.setDataHora(ConexaoBD.getDataHora(rs, "data_hora"));
        s.setDuracaoMin(rs.getInt("duracao_min"));
        s.setStatus(rs.getString("status"));

        Responsavel r = new Responsavel();
        r.setId(rs.getInt("id_responsavel"));
        r.setNome(rs.getString("r_nome"));
        Crianca cr = new Crianca();
        cr.setId(rs.getInt("id_crianca"));
        cr.setNome(rs.getString("c_nome"));
        cr.setDataNascimento(ConexaoBD.getData(rs, "c_nasc"));
        cr.setDiagnostico(rs.getString("c_diag"));
        cr.setResponsavel(r);

        Agendamento a = new Agendamento();
        a.setId(rs.getInt("id_agendamento"));
        a.setDataHora(ConexaoBD.getDataHora(rs, "a_data_hora"));
        a.setStatus(rs.getString("a_status"));
        a.setCrianca(cr);
        a.setSessao(s);
        s.setAgendamento(a);

        Psicopedagoga p = new Psicopedagoga();
        p.setId(rs.getInt("id_psicopedagoga"));
        p.setNome(rs.getString("f_nome"));
        p.setRegistroProfissional(rs.getString("f_registro"));
        s.setPsicopedagoga(p);
        return s;
    }
}
