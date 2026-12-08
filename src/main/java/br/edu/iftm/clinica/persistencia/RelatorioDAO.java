package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Agendamento;
import br.edu.iftm.clinica.modelo.Crianca;
import br.edu.iftm.clinica.modelo.ModeloRelatorio;
import br.edu.iftm.clinica.modelo.Psicopedagoga;
import br.edu.iftm.clinica.modelo.RelatorioEvolucao;
import br.edu.iftm.clinica.modelo.Responsavel;
import br.edu.iftm.clinica.modelo.Sessao;
import br.edu.iftm.clinica.modelo.StatusRelatorio;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» RelatorioDAO - CRUD da tabela relatorio_evolucao (histórico de relatórios). */
@Repository
public class RelatorioDAO {

    private static final String SELECT = "SELECT rel.*, m.nome AS m_nome, m.campos AS m_campos, "
            + "s.data_hora AS s_data, s.duracao_min AS s_duracao, s.status AS s_status, s.id_agendamento, s.id_psicopedagoga, "
            + "a.data_hora AS a_data, a.status AS a_status, a.id_crianca, c.nome AS c_nome, c.data_nascimento AS c_nasc, "
            + "c.id_responsavel, r.nome AS r_nome, f.nome AS f_nome, f.registro_profissional AS f_registro "
            + "FROM relatorio_evolucao rel "
            + "JOIN modelo_relatorio m ON m.id = rel.id_modelo "
            + "JOIN sessao s ON s.id = rel.id_sessao "
            + "JOIN agendamento a ON a.id = s.id_agendamento "
            + "JOIN crianca c ON c.id = a.id_crianca "
            + "JOIN responsavel r ON r.id = c.id_responsavel "
            + "JOIN funcionario f ON f.id = s.id_psicopedagoga ";

    private final ConexaoBD conexaoBD;

    public RelatorioDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(RelatorioEvolucao rel) {
        String sql = "INSERT INTO relatorio_evolucao (data_criacao, conteudo, status, data_visualizacao, id_sessao, id_modelo) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ConexaoBD.setDataHora(ps, 1, rel.getDataCriacao());
            ps.setString(2, rel.getConteudo());
            ps.setString(3, rel.getStatus().name());
            ConexaoBD.setDataHora(ps, 4, rel.getDataVisualizacao());
            ps.setInt(5, rel.getSessao().getId());
            ps.setInt(6, rel.getModelo().getId());
            ps.executeUpdate();
            rel.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public RelatorioEvolucao buscarPorId(int id) {
        List<RelatorioEvolucao> lista = consultar(SELECT + "WHERE rel.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public RelatorioEvolucao buscarPorSessao(int idSessao) {
        List<RelatorioEvolucao> lista = consultar(SELECT + "WHERE rel.id_sessao = ?", idSessao);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<RelatorioEvolucao> listar() {
        return consultar(SELECT + "ORDER BY s.data_hora DESC");
    }

    /** Relatórios em um estado do Diagrama de Estados (usado pela publicação automática). */
    public List<RelatorioEvolucao> listarPorStatus(StatusRelatorio status) {
        return consultar(SELECT + "WHERE rel.status = ? ORDER BY rel.id", status.name());
    }

    /** Relatórios publicados (Disponível ou Visualizado) das crianças do responsável. */
    public List<RelatorioEvolucao> listarPorResponsavel(int idResponsavel) {
        return consultar(SELECT + "WHERE c.id_responsavel = ? AND rel.status IN ('DISPONIVEL', 'VISUALIZADO') "
                + "ORDER BY s.data_hora DESC", idResponsavel);
    }

    public List<RelatorioEvolucao> listarPorPsicopedagoga(int idPsicopedagoga) {
        return consultar(SELECT + "WHERE s.id_psicopedagoga = ? ORDER BY s.data_hora DESC", idPsicopedagoga);
    }

    public void atualizar(RelatorioEvolucao rel) {
        String sql = "UPDATE relatorio_evolucao SET conteudo = ?, status = ?, data_visualizacao = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, rel.getConteudo());
            ps.setString(2, rel.getStatus().name());
            ConexaoBD.setDataHora(ps, 3, rel.getDataVisualizacao());
            ps.setInt(4, rel.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM relatorio_evolucao WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private List<RelatorioEvolucao> consultar(String sql, Object... parametros) {
        List<RelatorioEvolucao> lista = new ArrayList<>();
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

    private RelatorioEvolucao montar(ResultSet rs) throws SQLException {
        RelatorioEvolucao rel = new RelatorioEvolucao();
        rel.setId(rs.getInt("id"));
        rel.setDataCriacao(ConexaoBD.getDataHora(rs, "data_criacao"));
        rel.setConteudo(rs.getString("conteudo"));
        rel.setStatus(StatusRelatorio.valueOf(rs.getString("status")));
        rel.setDataVisualizacao(ConexaoBD.getDataHora(rs, "data_visualizacao"));

        ModeloRelatorio m = new ModeloRelatorio();
        m.setId(rs.getInt("id_modelo"));
        m.setNome(rs.getString("m_nome"));
        m.setCampos(rs.getString("m_campos"));
        rel.setModelo(m);

        Responsavel r = new Responsavel();
        r.setId(rs.getInt("id_responsavel"));
        r.setNome(rs.getString("r_nome"));
        Crianca cr = new Crianca();
        cr.setId(rs.getInt("id_crianca"));
        cr.setNome(rs.getString("c_nome"));
        cr.setDataNascimento(ConexaoBD.getData(rs, "c_nasc"));
        cr.setResponsavel(r);
        Agendamento a = new Agendamento();
        a.setId(rs.getInt("id_agendamento"));
        a.setDataHora(ConexaoBD.getDataHora(rs, "a_data"));
        a.setStatus(rs.getString("a_status"));
        a.setCrianca(cr);
        Psicopedagoga p = new Psicopedagoga();
        p.setId(rs.getInt("id_psicopedagoga"));
        p.setNome(rs.getString("f_nome"));
        p.setRegistroProfissional(rs.getString("f_registro"));
        Sessao s = new Sessao();
        s.setId(rs.getInt("id_sessao"));
        s.setDataHora(ConexaoBD.getDataHora(rs, "s_data"));
        s.setDuracaoMin(rs.getInt("s_duracao"));
        s.setStatus(rs.getString("s_status"));
        s.setAgendamento(a);
        s.setPsicopedagoga(p);
        s.setRelatorio(rel);
        a.setSessao(s);
        rel.setSessao(s);
        return rel;
    }
}
