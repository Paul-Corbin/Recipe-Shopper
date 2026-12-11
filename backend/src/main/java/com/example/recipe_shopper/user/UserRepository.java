package com.example.recipe_shopper.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByUsername(String username);

	Optional<User> findByEmailIgnoreCase(String email);

	Optional<User> findByUsernameIgnoreCase(String username);

	boolean existsByUsername(String username);

	boolean existsByUsernameIgnoreCase(String username);

	boolean existsByEmailIgnoreCase(String email);

	/** Taken by someone other than this user (for account changes). */
	boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
