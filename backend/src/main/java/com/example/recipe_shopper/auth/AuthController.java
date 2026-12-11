package com.example.recipe_shopper.auth;

import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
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
import com.example.recipe_shopper.recipe.MyRecipes;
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
	private final SignInSessions sessions;
	private final MyRecipes myRecipes;

	public AuthController(UserRepository users, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, SignInSessions sessions, MyRecipes myRecipes) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.sessions = sessions;
		this.myRecipes = myRecipes;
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
				.map(CurrentUser::of)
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
		sessions.start(authentication, body.keep(), request, response);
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
		myRecipes.create(user);
		UserPrincipal principal = UserPrincipal.of(user);
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				principal, null, principal.getAuthorities());
		sessions.start(authentication, false, request, response);
		return CurrentUser.of(user);
	}
}
