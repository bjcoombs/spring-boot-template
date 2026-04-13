package com.bjcoombs.template.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class FlywayMigrationTest {

  @Autowired private JdbcTemplate jdbc;
  @Autowired private Flyway flyway;

  @Test
  void allExpectedTablesExist() {
    final var tables =
        jdbc.queryForList(
            "SELECT LOWER(TABLE_NAME) FROM INFORMATION_SCHEMA.TABLES "
                + "WHERE UPPER(TABLE_SCHEMA) = 'PUBLIC'",
            String.class);
    assertThat(tables).contains("roles", "users", "widgets", "flyway_schema_history");
  }

  @Test
  void rolesTableHasExpectedColumns() {
    assertThat(columnsOf("roles")).containsExactlyInAnyOrder("id", "name");
  }

  @Test
  void usersTableHasExpectedColumns() {
    assertThat(columnsOf("users"))
        .containsExactlyInAnyOrder("id", "name", "email", "password", "role_id");
  }

  @Test
  void widgetsTableHasExpectedColumns() {
    assertThat(columnsOf("widgets"))
        .containsExactlyInAnyOrder(
            "id", "name", "description", "quantity", "created_at", "created_by");
  }

  @Test
  void flywayValidatesSuccessfully() {
    assertThatCode(() -> flyway.validate()).doesNotThrowAnyException();
  }

  @Test
  void v1MigrationIsApplied() {
    final MigrationInfo[] applied = flyway.info().applied();
    assertThat(applied).isNotEmpty();
    assertThat(applied[0].getVersion().getVersion()).isEqualTo("1");
    assertThat(applied[0].getState().isApplied()).isTrue();
  }

  private java.util.List<String> columnsOf(final String tableName) {
    return jdbc.queryForList(
        "SELECT LOWER(COLUMN_NAME) FROM INFORMATION_SCHEMA.COLUMNS "
            + "WHERE UPPER(TABLE_SCHEMA) = 'PUBLIC' AND LOWER(TABLE_NAME) = ?",
        String.class,
        tableName);
  }
}
