package com.openfinance.assistant.controller;

import com.openfinance.assistant.dto.QueryCapacityResponse;
import com.openfinance.assistant.dto.ReleaseRequest;
import com.openfinance.assistant.service.UsageLimitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administration of the service. Needs the administrator role.
 */
@Tag(name = "Administration", description = "Monthly limit of questions of the service; needs the administrator role")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

	private final UsageLimitService usage;

	/**
	 * Shows the monthly limit of questions of the service.
	 *
	 * @return the questions of the month, the limit and who can still ask
	 */
	@Operation(summary = "Show the limit of questions of the service",
			description = "Questions of all users in the month, the limit and who can still ask after it.")
	@GetMapping("/query-capacity")
	public QueryCapacityResponse capacity() {
		return QueryCapacityResponse.of(usage.capacity());
	}

	/**
	 * Changes who can ask after the limit, until the end of the month.
	 *
	 * @param jwt access token of the administrator
	 * @param body who can ask
	 * @return the limit after the change
	 */
	@Operation(summary = "Release or block the questions after the limit",
			description = "ADMIN releases them for administrators only, ALL for everyone and NONE blocks them again. "
					+ "It lasts until the end of the month.")
	@PutMapping("/query-capacity/release")
	public QueryCapacityResponse release(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ReleaseRequest body) {
		return QueryCapacityResponse.of(usage.release(body.release(), Long.parseLong(jwt.getSubject())));
	}

}
