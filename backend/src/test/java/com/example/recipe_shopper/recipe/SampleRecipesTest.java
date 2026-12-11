package com.example.recipe_shopper.recipe;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.user.UserRepository;

// Its own empty database, so recipes other tests left behind don't stop the seeding
@SpringBootTest(properties = {"app.sample-data=true",
		"spring.datasource.url=jdbc:h2:mem:sample_recipes;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE"})
@ActiveProfiles("test")
class SampleRecipesTest {

	@Autowired private RecipeRepository recipes;
	@Autowired private UserRepository users;
	@Autowired private RecipeListRepository lists;

	@Test
	void fillsAnEmptyDatabase() {
		assertThat(recipes.count()).isEqualTo(103);
		assertThat(users.findByUsername("sample_chef")).isPresent();
		// The long-named ones are newest, so they show first on Home
		assertThat(recipes.findAll(PageRequest.of(0, 1, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))))
				.getContent().get(0).getName()).startsWith("Slow-Roasted Garlic");
		// SampleLists ran after: 8 public lists for Discover Lists, plus the chef's My Recipes
		assertThat(lists.findPublic("", PageRequest.of(0, 50)).getTotalElements()).isEqualTo(8);
	}
}
