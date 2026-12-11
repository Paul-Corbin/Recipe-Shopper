package com.example.recipe_shopper.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.recipe_shopper.api.ApiException;
import com.example.recipe_shopper.auth.AuthRequests.ChangePasswordRequest;
import com.example.recipe_shopper.auth.AuthRequests.CurrentUser;
import com.example.recipe_shopper.auth.AuthRequests.UpdateAccountRequest;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/** The signed-in user's own account (the Account page). */
@RestController
@RequestMapping("/api/account")
public class AccountController {

	private final UserRepository users;
	private final SignInSessions sessions;
	private final PasswordEncoder passwordEncoder;

	public AccountController(UserRepository users, SignInSessions sessions, PasswordEncoder passwordEncoder) {
		this.users = users;
		this.sessions = sessions;
		this.passwordEncoder = passwordEncoder;
	}

	private User signedInUser(UserPrincipal principal) {
		return users.findById(principal.id())
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again..."));
	}

	/** Changes the username, email and/or light or dark theme; returns the updated user. */
	@PatchMapping
	@Transactional
	public CurrentUser update(@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody UpdateAccountRequest body,
			HttpServletRequest request, HttpServletResponse response) {
		User user = signedInUser(principal);

		if (body.username() != null) {
			String username = body.username().trim();
			// Changing only the capitals of your own username is fine
			if (users.existsByUsernameIgnoreCaseAndIdNot(username, user.getId())) {
				throw new ApiException(HttpStatus.CONFLICT, "That username is taken...");
			}
			user.setUsername(username);
		}
		if (body.email() != null) {
			String email = body.email().trim();
			if (users.existsByEmailIgnoreCaseAndIdNot(email, user.getId())) {
				throw new ApiException(HttpStatus.CONFLICT, "That email already has an account...");
			}
			user.setEmail(email);
		}
		if (body.theme() != null) {
			user.setTheme(body.theme());
		}

		try {
			users.saveAndFlush(user);
		} catch (DataIntegrityViolationException e) {
			// Someone took the username or email at the same moment
			throw new ApiException(HttpStatus.CONFLICT, "That username or email is taken...");
		}
		sessions.refresh(user, request, response);
		return CurrentUser.of(user);
	}

	/**
	 * Changes the password after checking the current one. This browser stays
	 * signed in; "Keep me signed in" cookies made with the old password stop
	 * working, except this browser's, which is issued again.
	 */
	@PostMapping("/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void changePassword(@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody ChangePasswordRequest body,
			HttpServletRequest request, HttpServletResponse response) {
		User user = signedInUser(principal);
		// 400 rather than 401, so the frontend doesn't take it to mean "signed out"
		if (!passwordEncoder.matches(body.currentPassword(), user.getPasswordHash())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Your current password is incorrect...");
		}
		if (passwordEncoder.matches(body.newPassword(), user.getPasswordHash())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Your new password must be different...");
		}
		user.setPasswordHash(passwordEncoder.encode(body.newPassword()));
		users.saveAndFlush(user);
		sessions.refresh(user, request, response);
	}
}
