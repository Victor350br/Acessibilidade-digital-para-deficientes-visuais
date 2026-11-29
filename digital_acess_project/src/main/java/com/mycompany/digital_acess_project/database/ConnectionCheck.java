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
                if (!esquemaDisponivel(connection)) {
                    System.err.println("A conexao funciona, mas faltam tabelas. Aplique database/schema.sql.");
                    System.exit(1);
                }
                System.out.println("Conexao com PostgreSQL estabelecida.");
                System.out.println("Banco: " + connection.getCatalog());
                System.out.println("As tres tabelas do assistente estao disponiveis.");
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

    private static boolean esquemaDisponivel(Connection conexao) throws SQLException {
        String consulta = """
                SELECT to_regclass('configuracao_usuario') IS NOT NULL
                   AND to_regclass('atalho_global') IS NOT NULL
                   AND to_regclass('tipo_elemento_interface') IS NOT NULL
                """;
        try (var comando = conexao.createStatement(); var resultado = comando.executeQuery(consulta)) {
            return resultado.next() && resultado.getBoolean(1);
        }
    }
}
