package com.example.recipe_shopper.recipe;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * A recipe's picture, kept in the database next to the recipe (one per recipe,
 * keyed by the recipe id). Served by GET /api/recipes/{id}/image.
 */
@Entity
@Table(name = "recipe_images")
public class RecipeImage {

	/** Largest picture accepted, in bytes (also set as the upload limit in application.properties). */
	public static final int MAX_BYTES = 5 * 1024 * 1024;

	@Id
	private Long recipeId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recipe_id")
	private Recipe recipe;

	/** e.g. image/jpeg */
	@Column(nullable = false, length = 50)
	private String contentType;

	/** bytea: PostgreSQL's type for raw bytes (H2, used in tests, accepts it too). */
	@Column(nullable = false, columnDefinition = "bytea")
	private byte[] data;

	protected RecipeImage() {
	}

	public RecipeImage(Recipe recipe, String contentType, byte[] data) {
		this.recipe = recipe;
		this.contentType = contentType;
		this.data = data;
	}

	public Long getRecipeId() { return recipeId; }

	public String getContentType() { return contentType; }

	public byte[] getData() { return data; }
}
