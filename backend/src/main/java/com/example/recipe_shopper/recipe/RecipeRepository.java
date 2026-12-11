package com.example.recipe_shopper.recipe;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

	/** A user's own recipes (My Recipes). */
	Page<Recipe> findByOwnerId(Long ownerId, Pageable pageable);

	/** Recipe search by name. */
	Page<Recipe> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
