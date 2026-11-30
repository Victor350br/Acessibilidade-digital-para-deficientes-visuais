package com.mycompany.digital_acess_project.dao;

import com.mycompany.digital_acess_project.database.PostgresConnection;
import com.mycompany.digital_acess_project.model.AtalhoGlobal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Operacoes de persistencia para a tabela atalho_global. */
public class AtalhoGlobalDAO {

    public AtalhoGlobal buscarAssistencia(int idConfiguracao) throws SQLException {
        return listarPorConfiguracao(idConfiguracao).stream()
                .filter(atalho -> AtalhoGlobal.ACAO_ASSISTENCIA.equals(atalho.getAcao()))
                .findFirst().orElse(null);
    }

    public void salvarAssistencia(int idConfiguracao, String letra) throws SQLException {
        AtalhoGlobal atalho = buscarAssistencia(idConfiguracao);
        if (atalho == null) {
            inserir(new AtalhoGlobal(idConfiguracao, AtalhoGlobal.ACAO_ASSISTENCIA, "CTRL+ALT", letra));
        } else {
            atalho.setTeclaModificadora("CTRL+ALT");
            atalho.setTeclaAcao(letra);
            if (!atualizar(atalho)) {
                throw new SQLException("Atalho não encontrado para atualização.");
            }
        }
    }

    public void inserir(AtalhoGlobal atalho) throws SQLException {
        String sql = "INSERT INTO atalho_global "
                + "(id_configuracao, acao, tecla_modificadora, tecla_acao) "
                + "VALUES (?, ?, ?, ?) RETURNING id_atalho";

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencher(comando, atalho);
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) {
                    atalho.setIdAtalho(resultado.getInt("id_atalho"));
                }
            }
        }
    }

    public List<AtalhoGlobal> listarPorConfiguracao(int idConfiguracao) throws SQLException {
        String sql = "SELECT id_atalho, id_configuracao, acao, tecla_modificadora, tecla_acao "
                + "FROM atalho_global WHERE id_configuracao = ? ORDER BY id_atalho";
        List<AtalhoGlobal> atalhos = new ArrayList<>();

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, idConfiguracao);
            try (ResultSet resultado = comando.executeQuery()) {
                while (resultado.next()) {
                    AtalhoGlobal atalho = new AtalhoGlobal(
                            resultado.getInt("id_configuracao"),
                            resultado.getString("acao"),
                            resultado.getString("tecla_modificadora"),
                            resultado.getString("tecla_acao")
                    );
                    atalho.setIdAtalho(resultado.getInt("id_atalho"));
                    atalhos.add(atalho);
                }
            }
        }
        return atalhos;
    }

    public boolean atualizar(AtalhoGlobal atalho) throws SQLException {
        String sql = "UPDATE atalho_global SET id_configuracao = ?, acao = ?, "
                + "tecla_modificadora = ?, tecla_acao = ? WHERE id_atalho = ?";

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencher(comando, atalho);
            comando.setInt(5, atalho.getIdAtalho());
            return comando.executeUpdate() == 1;
        }
    }

    public boolean excluir(int idAtalho) throws SQLException {
        String sql = "DELETE FROM atalho_global WHERE id_atalho = ?";
        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, idAtalho);
            return comando.executeUpdate() == 1;
        }
    }

    private void preencher(PreparedStatement comando, AtalhoGlobal atalho) throws SQLException {
        comando.setInt(1, atalho.getIdConfiguracao());
        comando.setString(2, atalho.getAcao());
        comando.setString(3, atalho.getTeclaModificadora());
        comando.setString(4, atalho.getTeclaAcao());
    }
}
