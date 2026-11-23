package com.mycompany.digital_acess_project.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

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
        String usuario = exigirVariavel("DB_USER");
        String senha = exigirVariavel("DB_PASSWORD");

        return DriverManager.getConnection(url, usuario, senha);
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
