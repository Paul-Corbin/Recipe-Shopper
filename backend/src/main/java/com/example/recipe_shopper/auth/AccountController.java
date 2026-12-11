package com.example.recipe_shopper.auth;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.recipe_shopper.api.ApiException;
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

	public AccountController(UserRepository users, SignInSessions sessions) {
		this.users = users;
		this.sessions = sessions;
	}

	/** Changes the username and/or email; returns the updated user. */
	@PatchMapping
	@Transactional
	public CurrentUser update(@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody UpdateAccountRequest body,
			HttpServletRequest request, HttpServletResponse response) {
		User user = users.findById(principal.id())
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in again..."));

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

		try {
			users.saveAndFlush(user);
		} catch (DataIntegrityViolationException e) {
			// Someone took the username or email at the same moment
			throw new ApiException(HttpStatus.CONFLICT, "That username or email is taken...");
		}
		sessions.refresh(user, request, response);
		return CurrentUser.of(user);
	}
}
