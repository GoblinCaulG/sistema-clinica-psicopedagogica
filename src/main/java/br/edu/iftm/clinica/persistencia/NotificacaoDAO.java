package br.edu.iftm.clinica.persistencia;

import br.edu.iftm.clinica.modelo.Notificacao;
import br.edu.iftm.clinica.modelo.Responsavel;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** «dao» NotificacaoDAO - CRUD da tabela notificacao. */
@Repository
public class NotificacaoDAO {

    private final ConexaoBD conexaoBD;

    public NotificacaoDAO(ConexaoBD conexaoBD) {
        this.conexaoBD = conexaoBD;
    }

    public void inserir(Notificacao n) {
        String sql = "INSERT INTO notificacao (mensagem, data_envio, lida, tipo, id_responsavel) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, n.getMensagem());
            ConexaoBD.setDataHora(ps, 2, n.getDataEnvio());
            ps.setBoolean(3, n.isLida());
            ps.setString(4, n.getTipo());
            ps.setInt(5, n.getResponsavel().getId());
            ps.executeUpdate();
            n.setId(ConexaoBD.idGerado(ps));
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public Notificacao buscarPorId(int id) {
        List<Notificacao> lista = consultar("SELECT * FROM notificacao WHERE id = ?", id);
        return lista.isEmpty() ? null : lista.get(0);
    }

    public List<Notificacao> listar() {
        return consultar("SELECT * FROM notificacao ORDER BY data_envio DESC");
    }

    public List<Notificacao> listarPorResponsavel(int idResponsavel) {
        return consultar("SELECT * FROM notificacao WHERE id_responsavel = ? ORDER BY data_envio DESC, id DESC", idResponsavel);
    }

    public void atualizar(Notificacao n) {
        String sql = "UPDATE notificacao SET mensagem = ?, data_envio = ?, lida = ?, tipo = ? WHERE id = ?";
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, n.getMensagem());
            ConexaoBD.setDataHora(ps, 2, n.getDataEnvio());
            ps.setBoolean(3, n.isLida());
            ps.setString(4, n.getTipo());
            ps.setInt(5, n.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    public void excluir(int id) {
        try (Connection c = conexaoBD.getConexao();
             PreparedStatement ps = c.prepareStatement("DELETE FROM notificacao WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
    }

    private List<Notificacao> consultar(String sql, Object... parametros) {
        List<Notificacao> lista = new ArrayList<>();
        try (Connection c = conexaoBD.getConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parametros.length; i++) {
                ps.setObject(i + 1, parametros[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notificacao n = new Notificacao();
                    n.setId(rs.getInt("id"));
                    n.setMensagem(rs.getString("mensagem"));
                    n.setDataEnvio(ConexaoBD.getDataHora(rs, "data_envio"));
                    n.setLida(rs.getBoolean("lida"));
                    n.setTipo(rs.getString("tipo"));
                    Responsavel r = new Responsavel();
                    r.setId(rs.getInt("id_responsavel"));
                    n.setResponsavel(r);
                    lista.add(n);
                }
            }
        } catch (SQLException e) {
            throw ConexaoBD.erro(e);
        }
        return lista;
    }
}
