package com.example.recipe_shopper.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Lets the frontend call the API from another origin.
 *
 * In development the Vite proxy forwards /api to this server, so the browser
 * sees one origin and CORS is not involved. This applies when the frontend is
 * served from elsewhere and calls the backend directly.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

	private final String[] allowedOrigins;

	public CorsConfig(@Value("${app.cors.allowed-origins}") String[] allowedOrigins) {
		this.allowedOrigins = allowedOrigins;
	}

	@Override
	public void addCorsMappings(CorsRegistry registry) {
		registry.addMapping("/api/**")
				.allowedOrigins(allowedOrigins)
				.allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
				.allowedHeaders("*")
				// Sign-in uses a session cookie, so browsers must send cookies cross-origin
				.allowCredentials(true)
				.maxAge(3600);
	}
}
