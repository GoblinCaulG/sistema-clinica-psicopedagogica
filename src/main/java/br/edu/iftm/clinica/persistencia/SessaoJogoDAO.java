package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.JogoDigital;
import br.edu.iftm.clinica.modelo.Sessao;
import br.edu.iftm.clinica.modelo.SessaoJogo;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» SessaoJogoDAO - CRUD da classe de associação SessaoJogo. */
@Repository
public class SessaoJogoDAO {

    private static final String SELECT = "SELECT sj.*, j.nome AS j_nome, j.habilidade_trabalhada AS j_hab, j.faixa_etaria AS j_faixa "
            + "FROM sessao_jogo sj JOIN jogo_digital j ON j.id = sj.id_jogo ";

    private final ConexaoBD conexaoBD;

    public SessaoJogoDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(SessaoJogo sj) {
        String sql = "INSERT INTO sessao_jogo (resultado, data_aplicacao, id_sessao, id_jogo) VALUES (?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sj.getResultado());
            ConexaoBD.setDataHora(ps, 2, sj.getDataAplicacao());
            ps.setInt(3, sj.getSessao().getId());
            ps.setInt(4, sj.getJogo().getId());
            ps.executeUpdate();
            sj.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public SessaoJogo buscarPorId(int id) {
        List<SessaoJogo> lista = consultar(SELECT + "WHERE sj.id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<SessaoJogo> listar() {
        return consultar(SELECT + "ORDER BY sj.data_aplicacao");
    }

    public List<SessaoJogo> listarPorSessao(int idSessao) {
        return consultar(SELECT + "WHERE sj.id_sessao = ? ORDER BY sj.data_aplicacao", idSessao);
    }

    public void atualizar(SessaoJogo sj) {
        String sql = "UPDATE sessao_jogo SET resultado = ?, data_aplicacao = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sj.getResultado());
            ConexaoBD.setDataHora(ps, 2, sj.getDataAplicacao());
            ps.setInt(3, sj.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM sessao_jogo WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private List<SessaoJogo> consultar(String sql, Object... parametros) {
        List<SessaoJogo> lista = new ArrayList<>();
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SessaoJogo sj = new SessaoJogo();
                    sj.setId(rs.getInt("id"));
                    sj.setResultado(rs.getString("resultado"));
                    sj.setDataAplicacao(ConexaoBD.getDataHora(rs, "data_aplicacao"));
                    Sessao s = new Sessao();
                    s.setId(rs.getInt("id_sessao"));
                    sj.setSessao(s);
                    JogoDigital j = new JogoDigital();
                    j.setId(rs.getInt("id_jogo"));
                    j.setNome(rs.getString("j_nome"));
                    j.setHabilidadeTrabalhada(rs.getString("j_hab"));
                    j.setFaixaEtaria(rs.getString("j_faixa"));
                    sj.setJogo(j);
                    lista.add(sj);
                }
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
        return lista;
    }
}
