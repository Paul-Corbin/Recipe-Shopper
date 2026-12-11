package com.example.recipe_shopper.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request and response bodies for {@link AuthController}. */
public final class AuthRequests {

	// Shared by sign-up and account changes
	static final String USERNAME_SIZE = "Usernames must be 3 to 50 characters...";
	static final String USERNAME_PATTERN = "[A-Za-z0-9._-]+";
	static final String USERNAME_CHARACTERS = "Usernames can only use letters, numbers, dots, dashes and underscores...";
	static final String EMAIL_INVALID = "Please enter a valid email...";
	static final String EMAIL_TOO_LONG = "That email is too long...";
	// BCrypt only uses the first 72 bytes of a password
	static final String PASSWORD_SIZE = "Passwords must be 8 to 72 characters...";

	private AuthRequests() {
	}

	public record SignInRequest(
			@NotBlank(message = "Please enter your username...") String username,
			@NotBlank(message = "Please enter your password...") String password,
			// Left out means no
			Boolean keepSignedIn) {

		public boolean keep() {
			return Boolean.TRUE.equals(keepSignedIn);
		}
	}

	public record SignUpRequest(
			@NotBlank(message = "Please fill in all fields...")
			@Size(min = 3, max = 50, message = USERNAME_SIZE)
			@Pattern(regexp = USERNAME_PATTERN, message = USERNAME_CHARACTERS)
			String username,
			@NotBlank(message = "Please fill in all fields...")
			@Email(message = EMAIL_INVALID)
			@Size(max = 255, message = EMAIL_TOO_LONG)
			String email,
			@NotBlank(message = "Please fill in all fields...")
			@Size(min = 8, max = 72, message = PASSWORD_SIZE)
			String password) {
	}

	/** Change Password: the current password, to prove it's really the user, and the new one. */
	public record ChangePasswordRequest(
			@NotBlank(message = "Please enter your current password...") String currentPassword,
			@NotBlank(message = "Please enter a new password...")
			@Size(min = 8, max = 72, message = PASSWORD_SIZE)
			String newPassword) {
	}

	/**
	 * Account changes: each field is optional, and a field left out stays as it is.
	 * The checks match sign-up's.
	 */
	public record UpdateAccountRequest(
			@Size(min = 3, max = 50, message = USERNAME_SIZE)
			@Pattern(regexp = USERNAME_PATTERN, message = USERNAME_CHARACTERS)
			String username,
			@Pattern(regexp = ".*\\S.*", message = EMAIL_INVALID)
			@Email(message = EMAIL_INVALID)
			@Size(max = 255, message = EMAIL_TOO_LONG)
			String email,
			@Pattern(regexp = "light|dark", message = "The theme must be light or dark...")
			String theme) {
	}

	/** The signed-in user, as the frontend sees it. */
	/** The signed-in user; theme is "light" or "dark", or null if they haven't chosen one. */
	public record CurrentUser(Long id, String username, String email, String theme) {

		public static CurrentUser of(com.example.recipe_shopper.user.User user) {
			return new CurrentUser(user.getId(), user.getUsername(), user.getEmail(), user.getTheme());
		}
	}
}
