package com.example.recipe_shopper.auth;

import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.RememberMeServices;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.recipe_shopper.api.ApiException;
import com.example.recipe_shopper.auth.AuthRequests.CurrentUser;
import com.example.recipe_shopper.auth.AuthRequests.SignInRequest;
import com.example.recipe_shopper.auth.AuthRequests.SignUpRequest;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/**
 * Sign up, sign in and who is signed in. Sign out is POST /api/auth/logout,
 * handled by Spring Security (see {@link SecurityConfig}).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final RememberMeServices rememberMeServices;
	private final SecurityContextRepository securityContextRepository;
	private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

	public AuthController(UserRepository users, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, RememberMeServices rememberMeServices,
			SecurityContextRepository securityContextRepository,
			SessionAuthenticationStrategy sessionAuthenticationStrategy) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.rememberMeServices = rememberMeServices;
		this.securityContextRepository = securityContextRepository;
		this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
	}

	/** Makes sure the XSRF-TOKEN cookie is set; the frontend calls this before its first POST if needed. */
	@GetMapping("/csrf")
	Map<String, String> csrf(CsrfToken token) {
		// Reading the token is what makes Spring write the cookie
		token.getToken();
		return Map.of("headerName", token.getHeaderName());
	}

	/** The signed-in user; 401 when nobody is signed in. */
	@GetMapping("/me")
	CurrentUser me(@AuthenticationPrincipal UserPrincipal principal) {
		return users.findById(principal.id())
				.map(AuthController::toCurrentUser)
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again..."));
	}

	@PostMapping("/login")
	CurrentUser login(@Valid @RequestBody SignInRequest body, HttpServletRequest request, HttpServletResponse response) {
		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(body.username().trim(), body.password()));
		} catch (AuthenticationException e) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect username or password...");
		}
		startSession(authentication, body.keep(), request, response);
		return me((UserPrincipal) authentication.getPrincipal());
	}

	/** Makes the account, then signs in (without "Keep me signed in"). */
	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	CurrentUser signup(@Valid @RequestBody SignUpRequest body, HttpServletRequest request, HttpServletResponse response) {
		String username = body.username().trim();
		String email = body.email().trim();
		if (users.existsByUsernameIgnoreCase(username)) {
			throw new ApiException(HttpStatus.CONFLICT, "That username is taken...");
		}
		if (users.existsByEmailIgnoreCase(email)) {
			throw new ApiException(HttpStatus.CONFLICT, "That email already has an account...");
		}
		User user;
		try {
			user = users.saveAndFlush(new User(username, email, passwordEncoder.encode(body.password())));
		} catch (DataIntegrityViolationException e) {
			// Someone took the username or email at the same moment
			throw new ApiException(HttpStatus.CONFLICT, "That username or email is taken...");
		}
		UserPrincipal principal = UserPrincipal.of(user);
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				principal, null, principal.getAuthorities());
		startSession(authentication, false, request, response);
		return toCurrentUser(user);
	}

	/** Stores the sign-in in the session, and adds the remember-me cookie when asked. */
	private void startSession(Authentication authentication, boolean keepSignedIn,
			HttpServletRequest request, HttpServletResponse response) {
		sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, request, response);
		if (keepSignedIn) {
			rememberMeServices.loginSuccess(request, response, authentication);
		}
	}

	private static CurrentUser toCurrentUser(User user) {
		return new CurrentUser(user.getId(), user.getUsername(), user.getEmail());
	}
}
