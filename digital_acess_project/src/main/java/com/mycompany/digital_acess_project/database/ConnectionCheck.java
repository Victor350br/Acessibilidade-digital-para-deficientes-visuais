package com.mycompany.digital_acess_project.database;

import java.sql.Connection;
import java.sql.SQLException;

/** Executa um teste simples de conexao sem abrir a interface grafica. */
public final class ConnectionCheck {

    private ConnectionCheck() {
    }

    public static void main(String[] args) {
        try (Connection connection = PostgresConnection.abrir()) {
            if (connection.isValid(3)) {
                System.out.println("Conexao com PostgreSQL estabelecida.");
                System.out.println("Banco: " + connection.getCatalog());
            } else {
                System.err.println("A conexao foi aberta, mas nao passou na validacao.");
                System.exit(1);
            }
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        } catch (SQLException e) {
            System.err.println("Falha na conexao com PostgreSQL. SQLState: "
                    + e.getSQLState());
            System.err.println("Confira o servico, o DB_URL, DB_USER e DB_PASSWORD.");
            System.exit(1);
        }
    }
}
