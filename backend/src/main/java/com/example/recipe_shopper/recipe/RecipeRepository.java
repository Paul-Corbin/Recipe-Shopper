package com.example.recipe_shopper.recipe;

import java.util.Collection;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.recipe_shopper.list.ListKind;

/**
 * Queries that take a viewerId only return recipes that user may see: public
 * ones, plus their own private ones. Pass {@link #NOBODY} when signed out.
 */
public interface RecipeRepository extends JpaRepository<Recipe, Long> {

	/** A viewer id no user has, for signed-out visitors. */
	long NOBODY = -1L;

	/** Recipes a user made. */
	Page<Recipe> findByOwnerId(Long ownerId, Pageable pageable);

	boolean existsByOwnerId(Long ownerId);

	/** All recipes the viewer may see whose name contains search (any case; "" for all). */
	@Query("""
			select r from Recipe r
			where (r.privateRecipe = false or r.owner.id = :viewerId)
			  and lower(r.name) like lower(concat('%', :search, '%'))""")
	Page<Recipe> findVisible(@Param("viewerId") long viewerId, @Param("search") String search, Pageable pageable);

	/**
	 * The recipes in a user's hidden list of the given kind (e.g. My Recipes)
	 * that they may see, whose name contains search (any case; "" for all).
	 * The pageable's sort applies to the recipes.
	 */
	@Query("""
			select r from Recipe r
			where r in (select listed from RecipeList l join l.recipes listed
			            where l.owner.id = :ownerId and l.kind = :kind)
			  and (r.privateRecipe = false or r.owner.id = :ownerId)
			  and lower(r.name) like lower(concat('%', :search, '%'))""")
	Page<Recipe> findInHiddenList(@Param("ownerId") Long ownerId, @Param("kind") ListKind kind,
			@Param("search") String search, Pageable pageable);

	/**
	 * The recipes in one list that the viewer may see, whose name contains search
	 * (any case; "" for all). The pageable's sort applies to the recipes.
	 */
	@Query("""
			select r from Recipe r
			where r in (select listed from RecipeList l join l.recipes listed where l.id = :listId)
			  and (r.privateRecipe = false or r.owner.id = :viewerId)
			  and lower(r.name) like lower(concat('%', :search, '%'))""")
	Page<Recipe> findInList(@Param("listId") Long listId, @Param("viewerId") long viewerId,
			@Param("search") String search, Pageable pageable);

	/** Which of these recipe ids are in the user's hidden list of the given kind. */
	@Query("""
			select listed.id from RecipeList l join l.recipes listed
			where l.owner.id = :ownerId and l.kind = :kind and listed.id in :recipeIds""")
	Set<Long> findIdsInHiddenList(@Param("ownerId") Long ownerId, @Param("kind") ListKind kind,
			@Param("recipeIds") Collection<Long> recipeIds);
}
