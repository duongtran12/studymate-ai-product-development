package com.tritagon.studymate.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.tritagon.studymate.user.AuthSession;
import com.tritagon.studymate.user.AuthSessionRepository;
import com.tritagon.studymate.user.ProfilePasswordChangeRequest;
import com.tritagon.studymate.user.ProfileService;

@SpringBootTest
@ActiveProfiles("test")
class AuthTransactionIntegrationTests {

	@Autowired private AuthService authService;
	@Autowired private ProfileService profileService;
	@Autowired private PasswordEncoder passwordEncoder;
	@Autowired private JdbcTemplate jdbc;
	@MockitoBean private AuthSessionRepository sessions;

	@DynamicPropertySource
	static void database(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", () -> "jdbc:h2:mem:auth-transaction;MODE=PostgreSQL;"
				+ "DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
	}

	@BeforeEach
	void clearUsers() {
		jdbc.update("DELETE FROM users");
	}

	@Test
	void failedInitialSessionDoesNotLeaveRegisteredAccount() {
		when(sessions.save(any(AuthSession.class))).thenThrow(new IllegalStateException("Session store unavailable"));

		assertThatThrownBy(() -> authService.register(
				new AuthRegisterRequest("rollback-register@example.test", "safe-password", "Learner")))
				.isInstanceOf(IllegalStateException.class);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE email = ?", Integer.class,
				"rollback-register@example.test")).isZero();
	}

	@Test
	void failedSessionRevocationDoesNotChangePassword() {
		String oldHash = passwordEncoder.encode("old-password");
		jdbc.update("INSERT INTO users (id, email, password_hash, display_name) VALUES (?, ?, ?, ?)",
				81L, "password-rollback@example.test", oldHash, "Learner");
		doThrow(new IllegalStateException("Session store unavailable")).when(sessions).deleteByUserId(81L);

		assertThatThrownBy(() -> profileService.changePassword(81L,
				new ProfilePasswordChangeRequest("old-password", "new-password")))
				.isInstanceOf(IllegalStateException.class);
		String storedHash = jdbc.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, 81L);
		assertThat(passwordEncoder.matches("old-password", storedHash)).isTrue();
		assertThat(passwordEncoder.matches("new-password", storedHash)).isFalse();
	}
}
