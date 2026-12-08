package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Agendamento;
import br.edu.iftm.clinica.modelo.Crianca;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.modelo.Secretaria;
import br.edu.iftm.clinica.modelo.Sessao;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** «dao» AgendamentoDAO - CRUD da tabela agendamento. */
@Repository
public class AgendamentoDAO {

    /** Duração de uma sessão usada para verificar se há horário disponível. */
    public static final int DURACAO_SESSAO_MIN = 50;

    private static final String SELECT = "SELECT a.*, c.nome AS c_nome, c.data_nascimento AS c_nasc, c.id_responsavel, "
            + "r.nome AS r_nome, r.telefone AS r_telefone, r.email AS r_email, f.nome AS f_nome, "
            + "s.id AS s_id, s.status AS s_status "
            + "FROM agendamento a "
            + "JOIN crianca c ON c.id = a.id_crianca "
            + "JOIN responsavel r ON r.id = c.id_responsavel "
            + "LEFT JOIN funcionario f ON f.id = a.id_secretaria "
            + "LEFT JOIN sessao s ON s.id_agendamento = a.id ";

    private final ConexaoBD conexaoBD;

    public AgendamentoDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Agendamento a) {
        String sql = "INSERT INTO agendamento (data_hora, status, id_crianca, id_secretaria) VALUES (?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, a);
            ps.executeUpdate();
            a.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Agendamento buscarPorId(int id) {
        List<Agendamento> lista = consultar(SELECT + "WHERE a.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Agendamento> listar() {
        return consultar(SELECT + "ORDER BY a.data_hora");
    }

    public List<Agendamento> listarPorStatus(String status) {
        return consultar(SELECT + "WHERE a.status = ? ORDER BY a.data_hora", status);
    }

    public List<Agendamento> listarPorResponsavel(int idResponsavel) {
        return consultar(SELECT + "WHERE c.id_responsavel = ? ORDER BY a.data_hora DESC", idResponsavel);
    }

    public List<Agendamento> listarPorCrianca(int idCrianca) {
        return consultar(SELECT + "WHERE a.id_crianca = ? ORDER BY a.data_hora DESC", idCrianca);
    }

    /** Agendamentos confirmados cuja sessão ainda não foi iniciada (agenda da psicopedagoga). */
    public List<Agendamento> listarConfirmadosSemSessao() {
        return consultar(SELECT + "WHERE a.status = 'CONFIRMADO' AND s.id IS NULL ORDER BY a.data_hora");
    }

    /**
     * Decisão "Há horário disponível?": existe outro agendamento registrado
     * (AGENDADO ou CONFIRMADO) a menos de 50 minutos do horário desejado?
     */
    public boolean existeConflito(LocalDateTime dataHora, int ignorarId) {
        String sql = "SELECT COUNT(*) FROM agendamento WHERE status IN ('AGENDADO', 'CONFIRMADO') AND id <> ? "
                   + "AND data_hora > ? AND data_hora < ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ignorarId);
            ps.setTimestamp(2, Timestamp.valueOf(dataHora.minusMinutes(DURACAO_SESSAO_MIN)));
            ps.setTimestamp(3, Timestamp.valueOf(dataHora.plusMinutes(DURACAO_SESSAO_MIN)));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void atualizar(Agendamento a) {
        String sql = "UPDATE agendamento SET data_hora = ?, status = ?, id_crianca = ?, id_secretaria = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            preencher(ps, a);
            ps.setInt(5, a.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM agendamento WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private void preencher(PreparedStatement ps, Agendamento a) throws SQLException {
        ConexaoBD.setDataHora(ps, 1, a.getDataHora());
        ps.setString(2, a.getStatus());
        ps.setInt(3, a.getCrianca().getId());
        ConexaoBD.setIdOuNulo(ps, 4, a.getSecretaria() == null ? 0 : a.getSecretaria().getId());
    }

    private List<Agendamento> consultar(String sql, Object... parametros) {
        List<Agendamento> lista = new ArrayList<>();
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

    private Agendamento montar(ResultSet rs) throws SQLException {
        Agendamento a = new Agendamento();
        a.setId(rs.getInt("id"));
        a.setDataHora(ConexaoBD.getDataHora(rs, "data_hora"));
        a.setStatus(rs.getString("status"));

        Responsavel r = new Responsavel();
        r.setId(rs.getInt("id_responsavel"));
        r.setNome(rs.getString("r_nome"));
        r.setTelefone(rs.getString("r_telefone"));
        r.setEmail(rs.getString("r_email"));

        Crianca cr = new Crianca();
        cr.setId(rs.getInt("id_crianca"));
        cr.setNome(rs.getString("c_nome"));
        cr.setDataNascimento(ConexaoBD.getData(rs, "c_nasc"));
        cr.setResponsavel(r);
        a.setCrianca(cr);

        int idSecretaria = rs.getInt("id_secretaria");
        if (idSecretaria > 0) {
            Secretaria s = new Secretaria();
            s.setId(idSecretaria);
            s.setNome(rs.getString("f_nome"));
            a.setSecretaria(s);
        }
        int idSessao = rs.getInt("s_id");
        if (idSessao > 0) {
            Sessao sessao = new Sessao();
            sessao.setId(idSessao);
            sessao.setStatus(rs.getString("s_status"));
            sessao.setAgendamento(a);
            a.setSessao(sessao);
        }
        return a;
    }
}
