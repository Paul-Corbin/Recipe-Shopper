package com.example.recipe_shopper.list;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.hibernate.annotations.CreationTimestamp;

import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * A named list of recipes, e.g. "Paul's Favorites" (RecipeCollection in the
 * frontend): a set of recipe ids, with no order and no duplicates. Pages sort
 * the recipes themselves. Shopping lists are built from a list's recipes'
 * ingredients, so they are not stored.
 *
 * A list with a {@link ListKind} is one the app keeps for its owner behind the
 * scenes, such as My Recipes; the unique (owner, kind) key finds it from the
 * user id and allows only one of each kind per user.
 */
@Entity
@Table(name = "recipe_lists", uniqueConstraints = @UniqueConstraint(
		name = "uk_recipe_lists_owner_kind", columnNames = {"owner_id", "kind"}))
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

	/** Null for ordinary lists; set for hidden lists the app keeps, like My Recipes. */
	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private ListKind kind;

	@ManyToMany
	@JoinTable(name = "recipe_list_recipes",
			joinColumns = @JoinColumn(name = "list_id"),
			inverseJoinColumns = @JoinColumn(name = "recipe_id"))
	private Set<Recipe> recipes = new HashSet<>();

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	protected RecipeList() {
	}

	public RecipeList(User owner, String name) {
		this.owner = owner;
		this.name = name;
	}

	/** A hidden list of the given kind; always private. */
	public static RecipeList hidden(User owner, ListKind kind) {
		RecipeList list = new RecipeList(owner, kind.name());
		list.kind = kind;
		return list;
	}

	public Long getId() { return id; }

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public User getOwner() { return owner; }

	public boolean isPrivate() { return privateList; }
	public void setPrivate(boolean privateList) { this.privateList = privateList; }

	public boolean isFavorites() { return favorites; }
	public void setFavorites(boolean favorites) { this.favorites = favorites; }

	public ListKind getKind() { return kind; }

	public Set<Recipe> getRecipes() { return recipes; }

	public Instant getCreatedAt() { return createdAt; }
}
