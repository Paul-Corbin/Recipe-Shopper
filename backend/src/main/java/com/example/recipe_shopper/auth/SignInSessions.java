package com.example.recipe_shopper.auth;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.rememberme.AbstractRememberMeServices;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import com.example.recipe_shopper.user.User;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Stores who is signed in: in the session, and in the "Keep me signed in" cookie when there is one. */
@Component
public class SignInSessions {

	private final RememberMeServices rememberMeServices;
	private final SecurityContextRepository securityContextRepository;
	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

	public SignInSessions(RememberMeServices rememberMeServices, SecurityContextRepository securityContextRepository,
			SessionAuthenticationStrategy sessionAuthenticationStrategy) {
		this.rememberMeServices = rememberMeServices;
		this.securityContextRepository = securityContextRepository;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
	}

	/** After sign-in or sign-up: a new session id, the sign-in saved, and the cookie added when asked. */
	public void start(Authentication authentication, boolean keepSignedIn,
			HttpServletRequest request, HttpServletResponse response) {
		sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
		save(authentication, request, response);
		if (keepSignedIn) {
			rememberMeServices.loginSuccess(request, response, authentication);
		}
	}

	/**
	 * After the user's account changes: the session gets the new details, and a
	 * "Keep me signed in" cookie, which holds the username, is issued again.
	 */
	public void refresh(User user, HttpServletRequest request, HttpServletResponse response) {
		UserPrincipal principal = UserPrincipal.of(user);
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				principal, null, principal.getAuthorities());
		save(authentication, request, response);
		if (hasRememberMeCookie(request)) {
			rememberMeServices.loginSuccess(request, response, authentication);
		}
	}

	private void save(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);
	}

	private static boolean hasRememberMeCookie(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return false;
		}
		for (Cookie cookie : cookies) {
			if (AbstractRememberMeServices.SPRING_SECURITY_REMEMBER_ME_COOKIE_KEY.equals(cookie.getName())) {
				return true;
			}
		}
		return false;
	}
}
