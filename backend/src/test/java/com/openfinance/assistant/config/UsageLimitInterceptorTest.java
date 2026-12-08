package com.openfinance.assistant.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.utils.JwtUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Unit tests for {@link UsageLimitInterceptor}.
 */
class UsageLimitInterceptorTest {

	private final UsageLimitService usage = mock(UsageLimitService.class);

	private final UsageLimitInterceptor interceptor = new UsageLimitInterceptor(usage, new JwtUtils());

	private final MockHttpServletRequest request = new MockHttpServletRequest();

	private final MockHttpServletResponse response = new MockHttpServletResponse();

	/**
	 * Removes the user of the test.
	 */
	@AfterEach
	void clearUser() {
		SecurityContextHolder.clearContext();
	}

	/**
	 * Checks that a public request is neither checked nor counted.
	 */
	@Test
	void letsPublicRequestsPass() {
		assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
		interceptor.afterCompletion(request, response, new Object(), null);

		verifyNoInteractions(usage);
	}

	/**
	 * Checks that a successful call of a user is counted with its IP.
	 */
	@Test
	void countsASuccessfulCall() {
		authenticate();
		when(usage.checkOther(7)).thenReturn(true);

		interceptor.preHandle(request, response, new Object());
		interceptor.afterCompletion(request, response, new Object(), null);

		verify(usage).record(7, UsageKind.OTHER, "127.0.0.1");
	}

	/**
	 * Checks that a call that failed is not counted.
	 */
	@Test
	void doesNotCountAFailedCall() {
		authenticate();
		when(usage.checkOther(7)).thenReturn(true);

		interceptor.preHandle(request, response, new Object());
		response.setStatus(400);
		interceptor.afterCompletion(request, response, new Object(), null);
		response.setStatus(200);
		interceptor.afterCompletion(request, response, new Object(), new IllegalStateException("failed"));

		verify(usage, never()).record(anyLong(), any(), anyString());
	}

	/**
	 * Checks that the calls of an administrator are not counted.
	 */
	@Test
	void doesNotCountAnAdministrator() {
		authenticate();

		interceptor.preHandle(request, response, new Object());
		interceptor.afterCompletion(request, response, new Object(), null);

		verify(usage, never()).record(anyLong(), any(), anyString());
	}

	/**
	 * Authenticates the request as user 7.
	 */
	private static void authenticate() {
		Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("7").build();
		SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
	}

}
