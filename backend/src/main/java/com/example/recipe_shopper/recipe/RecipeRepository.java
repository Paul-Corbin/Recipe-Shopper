package com.example.recipe_shopper.recipe;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.recipe_shopper.list.ListKind;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

	/** Recipes a user made. */
	Page<Recipe> findByOwnerId(Long ownerId, Pageable pageable);

	/** Recipe search by name. */
	Page<Recipe> findByNameContainingIgnoreCase(String name, Pageable pageable);

	/**
	 * The recipes in a user's hidden list of the given kind (e.g. My Recipes)
	 * whose name contains search (any case; "" for all). The pageable's sort
	 * applies to the recipes.
	 */
	@Query("""
			select r from Recipe r
			where r in (select listed from RecipeList l join l.recipes listed
			            where l.owner.id = :ownerId and l.kind = :kind)
			  and lower(r.name) like lower(concat('%', :search, '%'))""")
	Page<Recipe> findInHiddenList(@Param("ownerId") Long ownerId, @Param("kind") ListKind kind,
			@Param("search") String search, Pageable pageable);
}
