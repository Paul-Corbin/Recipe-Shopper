package com.example.recipe_shopper.mealdb;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.example.recipe_shopper.recipe.Ingredient;

/**
 * One meal from TheMealDB's API (its search.php "meals" entries), turned into
 * what a Recipe keeps: name, a short description, ingredients and steps.
 * TheMealDB has no times or servings, so those stay empty.
 */
public record MealDbMeal(String id, String name, String description, String imageUrl,
		List<Ingredient> ingredients, List<String> steps) {

	/** TheMealDB has at most 20 ingredient/measure pairs. */
	private static final int MAX_INGREDIENTS = 20;
	/** Lines that are only a step number or heading, like "STEP 1", "1." or "Step 2:" */
	private static final Pattern STEP_HEADING = Pattern.compile("(?i)^(step\\s*)?\\d+[.):]?$");
	/** A step number at the start of a line, like "STEP 1 ", "1. " or "2) " */
	private static final Pattern STEP_PREFIX = Pattern.compile("(?i)^(step\\s*\\d+[.):]?|\\d+[.)])\\s+");
	/** Sentence breaks, for instructions written as one long paragraph */
	private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])\\s+(?=[A-Z])");
	/** Longest size and prep the database keeps */
	private static final int MAX_SIZE = 50;
	private static final int MAX_TEXT = 255;

	/** Reads one meal; null if it has no id or name. */
	public static MealDbMeal from(Map<String, Object> meal) {
		String id = text(meal, "idMeal");
		String name = text(meal, "strMeal");
		if (id.isEmpty() || name.isEmpty()) {
			return null;
		}
		return new MealDbMeal(id, truncate(name, MAX_TEXT), description(meal), text(meal, "strMealThumb"),
				ingredients(meal), steps(text(meal, "strInstructions")));
	}

	private static String text(Map<String, Object> meal, String key) {
		Object value = meal.get(key);
		return value == null ? "" : value.toString().trim();
	}

	private static String truncate(String text, int max) {
		return text.length() <= max ? text : text.substring(0, max).trim();
	}

	/** e.g. "Syrian · Side. Imported from TheMealDB for testing." */
	static String description(Map<String, Object> meal) {
		List<String> parts = new ArrayList<>();
		String area = text(meal, "strArea");
		if (!area.isEmpty() && !area.equalsIgnoreCase("Unknown")) {
			parts.add(area);
		}
		String category = text(meal, "strCategory");
		if (!category.isEmpty()) {
			parts.add(category);
		}
		String kind = String.join(" · ", parts);
		return (kind.isEmpty() ? "" : kind + ". ") + "Imported from TheMealDB for testing.";
	}

	static List<Ingredient> ingredients(Map<String, Object> meal) {
		List<Ingredient> ingredients = new ArrayList<>();
		for (int i = 1; i <= MAX_INGREDIENTS; i++) {
			String name = text(meal, "strIngredient" + i);
			if (name.isEmpty()) {
				continue;
			}
			MealDbMeasure measure = MealDbMeasure.parse(text(meal, "strMeasure" + i));
			ingredients.add(new Ingredient(measure.amount(), truncate(measure.size(), MAX_SIZE),
					truncate(name, MAX_TEXT), truncate(measure.prep(), MAX_TEXT)));
		}
		return ingredients;
	}

	/**
	 * One step per line, without "STEP 1" headings or "1." numbers; a single
	 * paragraph is split into sentences instead.
	 */
	static List<String> steps(String instructions) {
		List<String> steps = new ArrayList<>();
		for (String line : instructions.split("\\r?\\n")) {
			String step = line.trim();
			if (step.isEmpty() || STEP_HEADING.matcher(step).matches()) {
				continue;
			}
			step = STEP_PREFIX.matcher(step).replaceFirst("").trim();
			if (!step.isEmpty()) {
				steps.add(step);
			}
		}
		if (steps.size() == 1) {
			steps = new ArrayList<>(List.of(SENTENCE_END.split(steps.get(0))));
		}
		// The app takes at most 100 steps
		return steps.size() > 100 ? steps.subList(0, 100) : steps;
	}
}
