package com.example.recipe_shopper.list;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Ordinary lists have no kind; hidden ones (like My Recipes) are found with {@link #findByOwnerIdAndKind}. */
public interface RecipeListRepository extends JpaRepository<RecipeList, Long> {

	/** A user's own lists, favorites first; hidden lists are left out. */
	List<RecipeList> findByOwnerIdAndKindIsNullOrderByFavoritesDescNameAsc(Long ownerId);

	Optional<RecipeList> findByOwnerIdAndFavoritesTrue(Long ownerId);

	/** Other users' public lists, optionally searched by name; hidden lists are left out. */
	Page<RecipeList> findByPrivateListFalseAndKindIsNullAndOwnerIdNotAndNameContainingIgnoreCase(
			Long ownerId, String name, Pageable pageable);

	/** A user's hidden list of this kind, e.g. their My Recipes. */
	Optional<RecipeList> findByOwnerIdAndKind(Long ownerId, ListKind kind);

	/** Discover Lists: every public list, from anyone, whose name contains search ("" for all). */
	@Query("""
			select l from RecipeList l
			where l.kind is null and l.privateList = false
			  and lower(l.name) like lower(concat('%', :search, '%'))""")
	Page<RecipeList> findPublic(@Param("search") String search, Pageable pageable);

	/**
	 * My Lists: the user's own lists, plus other users' lists they saved that are
	 * still public, whose name contains search ("" for all).
	 */
	@Query("""
			select l from RecipeList l
			where l.kind is null
			  and (l.owner.id = :userId
			       or (l.privateList = false
			           and l in (select saved from User u join u.savedLists saved where u.id = :userId)))
			  and lower(l.name) like lower(concat('%', :search, '%'))""")
	Page<RecipeList> findMine(@Param("userId") Long userId, @Param("search") String search, Pageable pageable);

	/** Which of the user's own ordinary lists hold this recipe. */
	@Query("""
			select l.id from RecipeList l join l.recipes r
			where l.owner.id = :ownerId and l.kind is null and r.id = :recipeId""")
	Set<Long> findOwnListIdsContaining(@Param("ownerId") Long ownerId, @Param("recipeId") Long recipeId);

	/** Takes a list off everyone's saved lists (My Lists), before it's deleted. */
	@Modifying(flushAutomatically = true)
	@Query(value = "delete from user_saved_lists where list_id = :listId", nativeQuery = true)
	int unsaveForEveryone(@Param("listId") Long listId);

	/** Takes a recipe out of every list, anyone's (hidden ones too), before it's deleted. */
	@Modifying(flushAutomatically = true)
	@Query(value = "delete from recipe_list_recipes where recipe_id = :recipeId", nativeQuery = true)
	int removeFromAllLists(@Param("recipeId") Long recipeId);
}
