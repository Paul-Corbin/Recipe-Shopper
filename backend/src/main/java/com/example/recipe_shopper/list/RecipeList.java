package com.example.recipe_shopper.list;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;

import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/**
 * A named list of recipes, e.g. "Paul's Favorites" (RecipeCollection in the
 * frontend). Shopping lists are built from a list's recipes' ingredients, so
 * they are not stored.
 */
@Entity
@Table(name = "recipe_lists")
public class RecipeList {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "owner_id", nullable = false)
	private User owner;

	/** Private lists are only for their owner; public ones show on Discover Lists. */
	@Column(name = "is_private", nullable = false)
	private boolean privateList = true;

	/** The owner's favorites list, which always shows first. One per user. */
	@Column(nullable = false)
	private boolean favorites;

	@ManyToMany
	@JoinTable(name = "recipe_list_recipes",
			joinColumns = @JoinColumn(name = "list_id"),
			inverseJoinColumns = @JoinColumn(name = "recipe_id"))
	@OrderColumn(name = "position")
	private List<Recipe> recipes = new ArrayList<>();

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected RecipeList() {
	}

	public RecipeList(User owner, String name) {
		this.owner = owner;
		this.name = name;
	}

	public Long getId() { return id; }

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public User getOwner() { return owner; }

	public boolean isPrivate() { return privateList; }
	public void setPrivate(boolean privateList) { this.privateList = privateList; }

	public boolean isFavorites() { return favorites; }
	public void setFavorites(boolean favorites) { this.favorites = favorites; }

	public List<Recipe> getRecipes() { return recipes; }

	public Instant getCreatedAt() { return createdAt; }
}
