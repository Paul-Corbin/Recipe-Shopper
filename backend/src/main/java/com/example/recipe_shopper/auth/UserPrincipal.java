package com.example.recipe_shopper.auth;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.example.recipe_shopper.user.User;

/** The signed-in user as Spring Security holds it. Carries the id so controllers can load the user. */
public record UserPrincipal(Long id, String username, String passwordHash) implements UserDetails {

	public static UserPrincipal of(User user) {
		return new UserPrincipal(user.getId(), user.getUsername(), user.getPasswordHash());
	}

	@Override
	public String getUsername() {
		return username;
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of();
	}
}
