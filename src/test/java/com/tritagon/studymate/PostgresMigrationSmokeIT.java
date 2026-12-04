package com.tritagon.studymate;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("postgres-smoke")
class PostgresMigrationSmokeIT {

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void startsAgainstPostgresAndAppliesAllMigrations() {
		assertThat(jdbc.queryForObject("SELECT version()", String.class)).contains("PostgreSQL");
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM flyway_schema_history WHERE success = true", Integer.class))
				.isGreaterThanOrEqualTo(8);
		for (String table : new String[] { "users", "courses", "documents", "study_sessions", "quizzes",
				"auth_sessions", "document_chunks", "document_file_deletions" }) {
			assertThat(jdbc.queryForObject("SELECT to_regclass(?)::text", String.class, "public." + table))
					.as("table %s", table)
					.contains(table);
		}
	}
}
