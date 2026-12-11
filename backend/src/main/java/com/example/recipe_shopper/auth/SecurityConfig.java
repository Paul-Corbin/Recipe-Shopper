package com.example.recipe_shopper.auth;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.rememberme.TokenBasedRememberMeServices;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.util.StringUtils;

/**
 * Sign-in with a session cookie. The frontend signs in through
 * {@link AuthController}; "Keep me signed in" adds a remember-me cookie.
 *
 * CSRF protection uses the single-page-app setup: the server sets an
 * XSRF-TOKEN cookie and the frontend sends it back in an X-XSRF-TOKEN header
 * on every request that changes something.
 */
@Configuration
public class SecurityConfig {

	private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, RememberMeServices rememberMeServices) throws Exception {
		http
				.cors(Customizer.withDefaults())
				.csrf(csrf -> csrf.spa())
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
						// Discover Recipes is open to everyone; My Recipes needs a signed-in user
						.requestMatchers("/api/recipes/mine", "/api/recipes/mine/**").authenticated()
						// Reading recipes is open to everyone (private ones only show to their owner)
						.requestMatchers(HttpMethod.GET, "/api/recipes", "/api/recipes/**").permitAll()
						// Reading lists likewise (private ones only show to their owner); My Lists needs a signed-in user
						.requestMatchers("/api/lists/mine", "/api/lists/mine/**").authenticated()
						.requestMatchers(HttpMethod.GET, "/api/lists", "/api/lists/**").permitAll()
						.requestMatchers("/error").permitAll()
						.anyRequest().authenticated())
				// Not signed in: answer 401 rather than a login page or a Basic-auth prompt
				.exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.rememberMe(rememberMe -> rememberMe.rememberMeServices(rememberMeServices))
				.logout(logout -> logout
						.logoutUrl("/api/auth/logout")
						.deleteCookies("JSESSIONID")
						.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	@Bean
	AuthenticationManager authenticationManager(AppUserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
		provider.setPasswordEncoder(passwordEncoder);
		return new ProviderManager(provider);
	}

	/**
	 * "Keep me signed in" cookies, valid for two weeks. AuthController adds one
	 * only when the box is ticked, so alwaysRemember just means "don't look for
	 * a form parameter".
	 */
	@Bean
	RememberMeServices rememberMeServices(AppUserDetailsService userDetailsService,
			@Value("${app.remember-me-key:}") String key) {
		if (!StringUtils.hasText(key)) {
			key = UUID.randomUUID().toString();
			log.warn("REMEMBER_ME_KEY is not set; \"Keep me signed in\" cookies will stop working when the server restarts.");
		}
		TokenBasedRememberMeServices services = new TokenBasedRememberMeServices(key, userDetailsService);
		services.setAlwaysRemember(true);
		return services;
	}

	@Bean
	SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	/** A new session id on sign-in, so a session id someone saw before can't be reused. */
	@Bean
	SessionAuthenticationStrategy sessionAuthenticationStrategy() {
		return new ChangeSessionIdAuthenticationStrategy();
	}
}
