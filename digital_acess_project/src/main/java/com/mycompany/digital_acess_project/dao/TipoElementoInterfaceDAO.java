package com.mycompany.digital_acess_project.dao;

import com.mycompany.digital_acess_project.database.PostgresConnection;
import com.mycompany.digital_acess_project.model.TipoElementoInterface;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Operacoes de persistencia para a tabela tipo_elemento_interface. */
public class TipoElementoInterfaceDAO {

    public void inserir(TipoElementoInterface tipo) throws SQLException {
        String sql = "INSERT INTO tipo_elemento_interface (nome, arquivo_audio_efeito) "
                + "VALUES (?, ?) RETURNING id_tipo_elemento";

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, tipo.getNome());
            comando.setString(2, tipo.getArquivoAudioEfeito());
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) {
                    tipo.setIdTipoElemento(resultado.getInt("id_tipo_elemento"));
                }
            }
        }
    }

    public List<TipoElementoInterface> listarTodos() throws SQLException {
        String sql = "SELECT id_tipo_elemento, nome, arquivo_audio_efeito "
                + "FROM tipo_elemento_interface ORDER BY id_tipo_elemento";
        List<TipoElementoInterface> tipos = new ArrayList<>();

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet resultado = comando.executeQuery()) {
            while (resultado.next()) {
                TipoElementoInterface tipo = new TipoElementoInterface(
                        resultado.getString("nome"),
                        resultado.getString("arquivo_audio_efeito")
                );
                tipo.setIdTipoElemento(resultado.getInt("id_tipo_elemento"));
                tipos.add(tipo);
            }
        }
        return tipos;
    }

    public boolean atualizar(TipoElementoInterface tipo) throws SQLException {
        String sql = "UPDATE tipo_elemento_interface SET nome = ?, arquivo_audio_efeito = ? "
                + "WHERE id_tipo_elemento = ?";
        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, tipo.getNome());
            comando.setString(2, tipo.getArquivoAudioEfeito());
            comando.setInt(3, tipo.getIdTipoElemento());
            return comando.executeUpdate() == 1;
        }
    }

    public boolean excluir(int idTipoElemento) throws SQLException {
        String sql = "DELETE FROM tipo_elemento_interface WHERE id_tipo_elemento = ?";
        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, idTipoElemento);
            return comando.executeUpdate() == 1;
        }
    }
}
