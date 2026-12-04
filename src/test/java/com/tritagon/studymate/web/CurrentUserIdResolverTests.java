package com.tritagon.studymate.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.server.ResponseStatusException;

import com.tritagon.studymate.user.AuthSessionRepository;

class CurrentUserIdResolverTests {

	@Test
	void rejectsForgedUserHeaderWhenLegacyModeIsDisabled() {
		NativeWebRequest request = mock(NativeWebRequest.class);
		when(request.getHeader("X-User-Id")).thenReturn("1");
		CurrentUserIdResolver resolver = new CurrentUserIdResolver(mock(AuthSessionRepository.class), false);

		assertThatThrownBy(() -> resolver.resolveArgument(null, null, request, null))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
	}

	@Test
	void permitsLegacyHeaderOnlyInExplicitTestMode() {
		NativeWebRequest request = mock(NativeWebRequest.class);
		when(request.getHeader("X-User-Id")).thenReturn("7");
		CurrentUserIdResolver resolver = new CurrentUserIdResolver(mock(AuthSessionRepository.class), true);

		assertThat(resolver.resolveArgument(null, null, request, null)).isEqualTo(7L);
	}
}
