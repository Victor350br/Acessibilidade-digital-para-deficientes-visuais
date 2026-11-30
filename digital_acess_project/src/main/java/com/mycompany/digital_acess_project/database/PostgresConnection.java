package com.mycompany.digital_acess_project.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Abre uma conexao com o PostgreSQL local usando configuracao do ambiente.
 */
public final class PostgresConnection {

    private static final String URL_PADRAO =
            "jdbc:postgresql://localhost:5434/acessibilidade_db";

    private PostgresConnection() {
        // Classe utilitaria: nao deve ser instanciada.
    }

    public static Connection abrir() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL", URL_PADRAO);
        String usuario = System.getenv("DB_USER");
        if (usuario == null || usuario.isBlank()) {
            usuario = URL_PADRAO.equals(url) ? "app_acessibilidade" : exigirVariavel("DB_USER");
        }
        String senha = System.getenv("DB_PASSWORD");

        Properties opcoes = new Properties();
        opcoes.setProperty("user", usuario);
        if (senha != null && !senha.isBlank()) {
            opcoes.setProperty("password", senha);
        }
        opcoes.setProperty("connectTimeout", "2");
        opcoes.setProperty("socketTimeout", "3");
        return DriverManager.getConnection(url, opcoes);
    }

    private static String exigirVariavel(String nome) {
        String valor = System.getenv(nome);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException(
                    "Configure a variavel de ambiente " + nome
                            + " antes de conectar ao banco."
            );
        }
        return valor;
    }
}
