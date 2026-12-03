package com.openfinance.assistant.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Registers the usage limit on every API.
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

	/** Questions to the model, which have their own limits. */
	static final String QUESTIONS_PATH = "/api/questions";

	private final UsageLimitInterceptor usageLimit;

	/**
	 * Applies the usage limit to the paths under {@code /api}, except the questions to the
	 * model, which {@code QuestionService} limits.
	 *
	 * @param registry interceptor registry
	 */
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(usageLimit).addPathPatterns("/api/**").excludePathPatterns(QUESTIONS_PATH);
	}

}
