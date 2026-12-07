package com.manuelca.aad.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

@Slf4j
@Component
@RequiredArgsConstructor
public class PostgresqlDriver {
    private final DatabaseProperties properties;

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(properties.getUrl(), properties.getUsername(), properties.getPassword());
    }

    @PostConstruct
    public void initializeDatabase() {
        try {
            Class.forName(properties.getDriverClassName());
            try (Connection connection = beginTransaction()) {
                try {
                    executeScript(connection, "sql/ddl/01_schema.sql");
                    executeScript(connection, "sql/ddl/02_procedures.sql");
                    commit(connection);
                    log.info("Esquema de AadTex preparado");
                } catch (SQLException | IOException e) {
                    rollback(connection);
                    throw e;
                }
            }
        } catch (ClassNotFoundException | SQLException | IOException e) {
            throw new IllegalStateException("No se pudo inicializar PostgreSQL. Comprueba que la base de datos esté arrancada.", e);
        }
    }

    private void executeScript(Connection connection, String path) throws IOException, SQLException {
        try (var input = new ClassPathResource(path).getInputStream();
             Statement statement = connection.createStatement()) {
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            // Se envía el archivo completo para respetar los ; internos de PL/pgSQL.
            statement.execute(sql);
        }
    }

    public Connection beginTransaction() throws SQLException {
        Connection connection = getConnection();
        try {
            connection.setAutoCommit(false);
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    public void commit(Connection connection) throws SQLException {
        connection.commit();
    }

    public void rollback(Connection connection) throws SQLException {
        connection.rollback();
    }
}
