package com.mycompany.digital_acess_project.dao;

import com.mycompany.digital_acess_project.database.PostgresConnection;
import com.mycompany.digital_acess_project.model.Configuracao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Persistencia de configuracao_usuario. emissaoSonora e um estado da UI e nao e persistida. */
public class ConfiguracaoDAO {

    public Configuracao buscarPrimeira() throws SQLException {
        String sql = "SELECT id_configuracao, volume_beep, volume_voz, rastreador_ativo "
                + "FROM configuracao_usuario ORDER BY id_configuracao LIMIT 1";

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet resultado = comando.executeQuery()) {
            return resultado.next() ? mapear(resultado) : null;
        }
    }

    /** Carrega a configuracao existente ou cria uma linha com os valores padrao. */
    public Configuracao obterOuCriarPadrao() throws SQLException {
        Configuracao configuracao = buscarPrimeira();
        if (configuracao != null) {
            return configuracao;
        }

        configuracao = new Configuracao();
        inserir(configuracao);
        return configuracao;
    }

    public void inserir(Configuracao configuracao) throws SQLException {
        String sql = "INSERT INTO configuracao_usuario "
                + "(volume_beep, volume_voz, rastreador_ativo) VALUES (?, ?, ?) "
                + "RETURNING id_configuracao";

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, configuracao.getVolumeBeep());
            comando.setInt(2, configuracao.getVolumeVoz());
            comando.setBoolean(3, configuracao.isRastreadorAtivo());
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) {
                    configuracao.setIdConfiguracao(resultado.getInt("id_configuracao"));
                }
            }
        }
    }

    public boolean atualizar(Configuracao configuracao) throws SQLException {
        String sql = "UPDATE configuracao_usuario SET volume_beep = ?, volume_voz = ?, "
                + "rastreador_ativo = ? WHERE id_configuracao = ?";

        try (Connection conexao = PostgresConnection.abrir();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, configuracao.getVolumeBeep());
            comando.setInt(2, configuracao.getVolumeVoz());
            comando.setBoolean(3, configuracao.isRastreadorAtivo());
            comando.setInt(4, configuracao.getIdConfiguracao());
            return comando.executeUpdate() == 1;
        }
    }

    /** Insere configuracoes novas e atualiza as que ja possuem chave primaria. */
    public void salvar(Configuracao configuracao) throws SQLException {
        if (configuracao.getIdConfiguracao() == 0) {
            inserir(configuracao);
        } else if (!atualizar(configuracao)) {
            throw new SQLException("Configuracao nao encontrada para atualizacao.");
        }
    }

    private Configuracao mapear(ResultSet resultado) throws SQLException {
        Configuracao configuracao = new Configuracao(
                resultado.getInt("volume_beep"),
                resultado.getInt("volume_voz"),
                resultado.getBoolean("rastreador_ativo"),
                true
        );
        configuracao.setIdConfiguracao(resultado.getInt("id_configuracao"));
        return configuracao;
    }
}
