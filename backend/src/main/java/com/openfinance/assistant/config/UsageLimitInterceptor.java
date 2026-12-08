package com.openfinance.assistant.config;

import com.openfinance.assistant.entity.UsageKind;
import com.openfinance.assistant.service.UsageLimitService;
import com.openfinance.assistant.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Applies the monthly limit of the APIs that do not call the model. Before the call it
 * rejects users that are no longer active or reached the limit; after it, it counts the call
 * if it succeeded.
 */
@Component
@RequiredArgsConstructor
public class UsageLimitInterceptor implements HandlerInterceptor {

	/** Request attribute with the id of the user whose call will be counted. */
	static final String COUNTED_USER = UsageLimitInterceptor.class.getName() + ".user";

	private final UsageLimitService usage;

	private final JwtUtils jwtUtils;

	/**
	 * Checks the user of an authenticated request; public requests pass.
	 *
	 * @param request current request
	 * @param response current response
	 * @param handler handler of the request
	 * @return always {@code true}; a rejection is an exception
	 */
	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
			long userId = jwtUtils.userId(token.getToken());
			if (usage.checkOther(userId)) {
				request.setAttribute(COUNTED_USER, userId);
			}
		}
		return true;
	}

	/**
	 * Counts the call when it succeeded.
	 *
	 * @param request current request
	 * @param response current response
	 * @param handler handler of the request
	 * @param ex error not handled, or {@code null}
	 */
	@Override
	public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
			Exception ex) {
		if (request.getAttribute(COUNTED_USER) instanceof Long userId && ex == null
				&& response.getStatus() / 100 == 2) {
			usage.record(userId, UsageKind.OTHER, request.getRemoteAddr());
		}
	}

}
