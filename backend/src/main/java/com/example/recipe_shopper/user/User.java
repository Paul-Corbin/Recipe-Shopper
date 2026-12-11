package com.example.recipe_shopper.user;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.hibernate.annotations.CreationTimestamp;

import com.example.recipe_shopper.list.RecipeList;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

/** An account. The table is "users" because "user" is reserved in PostgreSQL. */
@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 50)
	private String username;

	@Column(nullable = false, unique = true)
	private String email;

	/** A hash from a password encoder, never the password itself. */
	@Column(nullable = false)
	private String passwordHash;

	/** Other users' public lists this user saved; they show on My Lists. */
	@ManyToMany
	@JoinTable(name = "user_saved_lists",
			joinColumns = @JoinColumn(name = "user_id"),
			inverseJoinColumns = @JoinColumn(name = "list_id"))
	private Set<RecipeList> savedLists = new HashSet<>();

	/** The app's light or dark theme, chosen with the switch in the top bar; null until chosen (the app shows dark). */
	@Column(length = 10)
	private String theme;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected User() {
	}

	public User(String username, String email, String passwordHash) {
		this.username = username;
		this.email = email;
		this.passwordHash = passwordHash;
	}

	public Long getId() { return id; }

	public String getUsername() { return username; }
	public void setUsername(String username) { this.username = username; }

	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }

	public String getTheme() { return theme; }
	public void setTheme(String theme) { this.theme = theme; }

	public String getPasswordHash() { return passwordHash; }
	public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

	public Set<RecipeList> getSavedLists() { return savedLists; }

	public Instant getCreatedAt() { return createdAt; }
}
