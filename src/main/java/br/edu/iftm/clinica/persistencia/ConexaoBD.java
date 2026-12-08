package br.edu.iftm.clinica.persistencia;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ConexaoBD - Diagrama de Classes (pacote persistencia).
 * getConexao(): Connection entrega conexões com o Banco de Dados (PostgreSQL) clinica_db,
 * configurado em application.properties. Usada por todos os DAOs.
 */
@Component
public class ConexaoBD {

    private final DataSource dataSource;

    public ConexaoBD(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Connection getConexao() throws SQLException {
        return dataSource.getConnection();
    }

    // ---- utilitários de conversão usados pelos DAOs ----

    static void setData(PreparedStatement ps, int indice, LocalDate data) throws SQLException {
        if (data == null) {
            ps.setNull(indice, Types.DATE);
        } else {
            ps.setDate(indice, Date.valueOf(data));
        }
    }

    static void setDataHora(PreparedStatement ps, int indice, LocalDateTime dataHora) throws SQLException {
        if (dataHora == null) {
            ps.setNull(indice, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(indice, Timestamp.valueOf(dataHora));
        }
    }

    static void setIdOuNulo(PreparedStatement ps, int indice, int id) throws SQLException {
        if (id <= 0) {
            ps.setNull(indice, Types.INTEGER);
        } else {
            ps.setInt(indice, id);
        }
    }

    static LocalDate getData(ResultSet rs, String coluna) throws SQLException {
        Date data = rs.getDate(coluna);
        return data == null ? null : data.toLocalDate();
    }

    static LocalDateTime getDataHora(ResultSet rs, String coluna) throws SQLException {
        Timestamp ts = rs.getTimestamp(coluna);
        return ts == null ? null : ts.toLocalDateTime();
    }

    static int idGerado(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    static IllegalStateException erro(SQLException e) {
        return new IllegalStateException("Erro ao acessar o banco de dados: " + e.getMessage(), e);
    }
}
