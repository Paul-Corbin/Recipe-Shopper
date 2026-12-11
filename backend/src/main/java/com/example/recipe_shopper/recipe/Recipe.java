package com.example.recipe_shopper.recipe;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.example.recipe_shopper.user.User;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/**
 * A recipe a user added. The card footer ("Prep time: 20 mins.") is not stored:
 * it is built from prepMinutes and cookMinutes.
 */
@Entity
@Table(name = "recipes")
public class Recipe {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** The user who added the recipe. */
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "owner_id", nullable = false)
	private User owner;

	@Column(nullable = false)
	private String name;

	@Column(columnDefinition = "text")
	private String description;

	/** Where the picture is served from; null when there is none. */
	private String imageUrl;

	private Integer prepMinutes;

	private Integer cookMinutes;

	private Integer servings;

	/** Private recipes are only for their owner; everyone else can't see them anywhere. New recipes are public. */
	@ColumnDefault("false")
	@Column(name = "is_private", nullable = false)
	private boolean privateRecipe;

	@ElementCollection
	@CollectionTable(name = "recipe_ingredients", joinColumns = @JoinColumn(name = "recipe_id"))
	@OrderColumn(name = "position")
	private List<Ingredient> ingredients = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "recipe_steps", joinColumns = @JoinColumn(name = "recipe_id"))
	@OrderColumn(name = "position")
	@Column(name = "step", nullable = false, columnDefinition = "text")
	private List<String> steps = new ArrayList<>();

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(nullable = false)
	private Instant updatedAt;

	protected Recipe() {
	}

	public Recipe(User owner, String name) {
		this.owner = owner;
		this.name = name;
	}

	public Long getId() { return id; }

	public User getOwner() { return owner; }

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }

	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }

	public String getImageUrl() { return imageUrl; }
	public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

	public Integer getPrepMinutes() { return prepMinutes; }
	public void setPrepMinutes(Integer prepMinutes) { this.prepMinutes = prepMinutes; }

	public Integer getCookMinutes() { return cookMinutes; }
	public void setCookMinutes(Integer cookMinutes) { this.cookMinutes = cookMinutes; }

	public Integer getServings() { return servings; }
	public void setServings(Integer servings) { this.servings = servings; }

	public boolean isPrivate() { return privateRecipe; }
	public void setPrivate(boolean privateRecipe) { this.privateRecipe = privateRecipe; }

	/** Whether this user (null = signed out) may see it: it's public, or it's theirs. */
	public boolean isVisibleTo(Long userId) {
		return !privateRecipe || owner.getId().equals(userId);
	}

	public List<Ingredient> getIngredients() { return ingredients; }

	public List<String> getSteps() { return steps; }

	public Instant getCreatedAt() { return createdAt; }

	public Instant getUpdatedAt() { return updatedAt; }
}
