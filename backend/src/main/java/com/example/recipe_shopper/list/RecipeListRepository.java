package com.example.recipe_shopper.list;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeListRepository extends JpaRepository<RecipeList, Long> {

	/** A user's own lists, favorites first (My Lists). */
	List<RecipeList> findByOwnerIdOrderByFavoritesDescNameAsc(Long ownerId);

	Optional<RecipeList> findByOwnerIdAndFavoritesTrue(Long ownerId);

	/** Other users' public lists (Discover Lists), optionally searched by name. */
	Page<RecipeList> findByPrivateListFalseAndOwnerIdNotAndNameContainingIgnoreCase(
			Long ownerId, String name, Pageable pageable);
}
