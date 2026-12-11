package com.example.recipe_shopper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.Pageable;

import com.example.recipe_shopper.list.ListKind;
import com.example.recipe_shopper.list.RecipeList;
import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.recipe.Ingredient;
import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.recipe.RecipeRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

@DataJpaTest
class DataModelTest {

	@Autowired private TestEntityManager em;
	@Autowired private UserRepository users;
	@Autowired private RecipeRepository recipes;
	@Autowired private RecipeListRepository lists;

	@Test
	void recipeKeepsIngredientsAndStepsInOrder() {
		User paul = em.persist(new User("paul", "paul@example.com", "hash"));
		Recipe recipe = new Recipe(paul, "Garlic Chicken Pasta");
		recipe.setPrepMinutes(20);
		recipe.getIngredients().add(new Ingredient(new BigDecimal("1.5"), "cloves", "garlic", "minced"));
		recipe.getIngredients().add(new Ingredient(null, "", "salt", "to taste"));
		recipe.getSteps().add("Boil the pasta.");
		recipe.getSteps().add("Cook the chicken.");
		Long id = em.persistAndFlush(recipe).getId();
		em.clear();

		Recipe loaded = recipes.findById(id).orElseThrow();
		assertThat(loaded.getIngredients()).extracting(Ingredient::getName).containsExactly("garlic", "salt");
		assertThat(loaded.getIngredients().get(0).getAmount()).isEqualByComparingTo("1.5");
		assertThat(loaded.getIngredients().get(1).getAmount()).isNull();
		assertThat(loaded.getSteps()).containsExactly("Boil the pasta.", "Cook the chicken.");
		assertThat(loaded.getCreatedAt()).isNotNull();
		assertThat(recipes.findByOwnerId(paul.getId(), Pageable.unpaged())).hasSize(1);
	}

	@Test
	void listsSavedListsAndDiscover() {
		User paul = em.persist(new User("paul", "paul@example.com", "hash"));
		User ana = em.persist(new User("ana", "ana@example.com", "hash"));
		Recipe tacos = em.persist(new Recipe(ana, "Fish Tacos"));
		Recipe soup = em.persist(new Recipe(ana, "Lentil Soup"));

		RecipeList favorites = new RecipeList(paul, "Paul's Favorites");
		favorites.setFavorites(true);
		favorites.getRecipes().add(soup);
		em.persist(favorites);
		em.persist(new RecipeList(paul, "Another"));

		RecipeList weeknight = new RecipeList(ana, "Weeknight Dinners");
		weeknight.setPrivate(false);
		weeknight.getRecipes().add(tacos);
		weeknight.getRecipes().add(soup);
		em.persist(weeknight);
		em.persist(new RecipeList(ana, "Secret Weeknight Stuff"));

		paul.getSavedLists().add(weeknight);
		em.flush();
		em.clear();

		assertThat(lists.findByOwnerIdAndKindIsNullOrderByFavoritesDescNameAsc(paul.getId()))
				.extracting(RecipeList::getName).containsExactly("Paul's Favorites", "Another");
		assertThat(lists.findByOwnerIdAndFavoritesTrue(paul.getId())).isPresent();
		assertThat(lists.findByPrivateListFalseAndKindIsNullAndOwnerIdNotAndNameContainingIgnoreCase(
				paul.getId(), "weeknight", Pageable.unpaged()))
				.extracting(RecipeList::getName).containsExactly("Weeknight Dinners");
		assertThat(lists.findById(weeknight.getId()).orElseThrow().getRecipes())
				.extracting(Recipe::getName).containsExactlyInAnyOrder("Fish Tacos", "Lentil Soup");
		assertThat(users.findByUsername("paul").orElseThrow().getSavedLists())
				.extracting(RecipeList::getName).containsExactly("Weeknight Dinners");
		assertThat(users.existsByEmailIgnoreCase("ANA@example.com")).isTrue();
	}

	@Test
	void hiddenListsStayOffMyListsAndDiscoverAndThereIsOnePerKind() {
		User paul = em.persist(new User("paul", "paul@example.com", "hash"));
		User ana = em.persist(new User("ana", "ana@example.com", "hash"));
		Recipe soup = em.persist(new Recipe(ana, "Lentil Soup"));
		RecipeList anasRecipes = RecipeList.hidden(ana, ListKind.MY_RECIPES);
		anasRecipes.setPrivate(false);
		anasRecipes.getRecipes().add(soup);
		anasRecipes.getRecipes().add(soup);
		em.persist(anasRecipes);
		em.persist(new RecipeList(ana, "Soups"));
		em.persist(new RecipeList(ana, "Stews"));
		em.flush();
		em.clear();

		assertThat(lists.findByOwnerIdAndKindIsNullOrderByFavoritesDescNameAsc(ana.getId()))
				.extracting(RecipeList::getName).containsExactly("Soups", "Stews");
		assertThat(lists.findByPrivateListFalseAndKindIsNullAndOwnerIdNotAndNameContainingIgnoreCase(
				paul.getId(), "", Pageable.unpaged())).isEmpty();
		RecipeList found = lists.findByOwnerIdAndKind(ana.getId(), ListKind.MY_RECIPES).orElseThrow();
		assertThat(found.getRecipes()).hasSize(1);
		assertThat(recipes.findInHiddenList(ana.getId(), ListKind.MY_RECIPES, "SOUP", Pageable.unpaged())).hasSize(1);
		assertThat(recipes.findInHiddenList(paul.getId(), ListKind.MY_RECIPES, "", Pageable.unpaged())).isEmpty();

		// A second My Recipes for the same user is refused by the database
		User anaAgain = em.find(User.class, ana.getId());
		assertThatThrownBy(() -> em.persistAndFlush(RecipeList.hidden(anaAgain, ListKind.MY_RECIPES)))
				.isInstanceOf(org.hibernate.exception.ConstraintViolationException.class);
	}
}
