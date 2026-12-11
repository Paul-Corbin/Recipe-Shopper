package com.example.recipe_shopper.list;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Ordinary lists only have no kind; hidden ones are found with {@link #findByOwnerIdAndKind}. */
public interface RecipeListRepository extends JpaRepository<RecipeList, Long> {

	/** A user's own lists, favorites first (My Lists); hidden lists are left out. */
	List<RecipeList> findByOwnerIdAndKindIsNullOrderByFavoritesDescNameAsc(Long ownerId);

	Optional<RecipeList> findByOwnerIdAndFavoritesTrue(Long ownerId);

	/** Other users' public lists (Discover Lists), optionally searched by name; hidden lists are left out. */
	Page<RecipeList> findByPrivateListFalseAndKindIsNullAndOwnerIdNotAndNameContainingIgnoreCase(
			Long ownerId, String name, Pageable pageable);

	/** A user's hidden list of this kind, e.g. their My Recipes. */
	Optional<RecipeList> findByOwnerIdAndKind(Long ownerId, ListKind kind);
}
