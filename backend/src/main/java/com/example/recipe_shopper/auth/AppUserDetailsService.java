package com.example.recipe_shopper.auth;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.example.recipe_shopper.user.UserRepository;

/** Looks users up by username, ignoring case, for sign-in and "Keep me signed in" cookies. */
@Service
public class AppUserDetailsService implements UserDetailsService {

	private final UserRepository users;

	public AppUserDetailsService(UserRepository users) {
		this.users = users;
	}

	@Override
	public UserDetails loadUserByUsername(String username) {
		return users.findByUsernameIgnoreCase(username)
				.map(UserPrincipal::of)
				.orElseThrow(() -> new UsernameNotFoundException("No user " + username));
	}
}
