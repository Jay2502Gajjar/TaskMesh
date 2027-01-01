package com.taskmesh;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class TaskMeshApplicationTests {

    @Autowired
    private DataSource dataSource;

    @Test
    void contextLoads() {
    }

    @Test
    void testDatabaseUsesIsolatedH2InstanceAndRespondsToBasicQuery() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT 1")) {

            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualToIgnoringCase("H2");
            assertThat(resultSet.next()).isTrue();
            assertThat(resultSet.getInt(1)).isEqualTo(1);
        }
    }

    @Test
    void flywayAppliedWorkflowsMigrationWithExpectedSchema() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {

            try (ResultSet history = statement.executeQuery(
                    "SELECT version, description, success FROM flyway_schema_history WHERE version = '1'")) {
                assertThat(history.next()).isTrue();
                assertThat(history.getString("description")).isEqualTo("create workflows table");
                assertThat(history.getBoolean("success")).isTrue();
            }

            DatabaseMetaData metaData = connection.getMetaData();
            List<String> columns = new ArrayList<>();
            System.out.println("=== Inspected workflows schema (H2 test DB) ===");
            try (ResultSet rs = metaData.getColumns(null, null, "workflows", null)) {
                while (rs.next()) {
                    String colName = rs.getString("COLUMN_NAME").toLowerCase();
                    String typeName = rs.getString("TYPE_NAME");
                    int size = rs.getInt("COLUMN_SIZE");
                    String nullable = rs.getInt("NULLABLE") == DatabaseMetaData.columnNoNulls ? "NOT NULL" : "NULL";
                    System.out.printf("  %s %s(%d) %s%n", colName, typeName, size, nullable);
                    columns.add(colName);
                }
            }

            assertThat(columns).containsExactlyInAnyOrder(
                    "id", "name", "description", "status", "created_at", "updated_at"
            );

            List<String> primaryKeys = new ArrayList<>();
            try (ResultSet pk = metaData.getPrimaryKeys(null, null, "workflows")) {
                while (pk.next()) {
                    primaryKeys.add(pk.getString("COLUMN_NAME").toLowerCase());
                }
            }

            assertThat(primaryKeys).containsExactly("id");
        }
    }
}
