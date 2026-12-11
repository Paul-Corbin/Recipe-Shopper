package com.example.recipe_shopper.mealdb;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.example.recipe_shopper.recipe.Ingredient;

class MealDbMealTest {

	@Test
	void readsAMeal() {
		Map<String, Object> raw = new HashMap<>();
		raw.put("idMeal", "53094");
		raw.put("strMeal", "Baba Ghanoush");
		raw.put("strArea", "Syrian");
		raw.put("strCategory", "Side");
		raw.put("strMealThumb", "https://example.com/baba.jpg");
		raw.put("strInstructions", "STEP 1\r\nGrill the eggplants.\r\n\r\nSTEP 2\r\n2. Blend with tahini.\r\n");
		raw.put("strIngredient1", "Egg Plants");
		raw.put("strMeasure1", "4 large");
		raw.put("strIngredient2", "Garlic");
		raw.put("strMeasure2", "2 cloves");
		raw.put("strIngredient3", " ");
		raw.put("strMeasure3", " ");
		raw.put("strIngredient4", null);

		MealDbMeal meal = MealDbMeal.from(raw);

		assertThat(meal.name()).isEqualTo("Baba Ghanoush");
		assertThat(meal.description()).isEqualTo("Syrian · Side. Imported from TheMealDB for testing.");
		assertThat(meal.steps()).containsExactly("Grill the eggplants.", "Blend with tahini.");
		assertThat(meal.ingredients()).extracting(Ingredient::getName).containsExactly("Egg Plants", "Garlic");
		assertThat(meal.ingredients().get(1).getSize()).isEqualTo("cloves");
	}

	@Test
	void splitsOneParagraphIntoSentencesAndSkipsUnknownArea() {
		assertThat(MealDbMeal.steps("Heat the oil. Fry the onions! Serve hot."))
				.containsExactly("Heat the oil.", "Fry the onions!", "Serve hot.");
		assertThat(MealDbMeal.description(Map.of("strArea", "Unknown", "strCategory", "Dessert")))
				.isEqualTo("Dessert. Imported from TheMealDB for testing.");
	}

	@Test
	void needsAnIdAndName() {
		assertThat(MealDbMeal.from(Map.of("idMeal", "1"))).isNull();
	}
}
