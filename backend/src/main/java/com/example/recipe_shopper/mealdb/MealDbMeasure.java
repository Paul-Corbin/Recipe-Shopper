package com.example.recipe_shopper.mealdb;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Splits one of TheMealDB's free-text measures ("2 tsp", "600g", "1 1/2 cups
 * chopped", "½ cup", "Juice of 1") into the amount, size and prep that an
 * {@link com.example.recipe_shopper.recipe.Ingredient} keeps. Anything it can't
 * read as a number and unit is kept whole as the prep, so nothing is lost.
 */
public record MealDbMeasure(BigDecimal amount, String size, String prep) {

	private static final Map<String, String> UNICODE_FRACTIONS = Map.of(
			"½", " 1/2", "¼", " 1/4", "¾", " 3/4", "⅓", " 1/3", "⅔", " 2/3", "⅛", " 1/8");

	/** A whole or decimal number, a mixed number ("1 1/2") or a fraction, then the rest. */
	private static final Pattern AMOUNT = Pattern.compile(
			"^(\\d+(?:\\.\\d+)?\\s+\\d+/\\d+|\\d+/\\d+|\\d+(?:\\.\\d+)?)\\s*(.*)$");

	/** A range like "2-3" or "2 - 3": kept whole as the prep, since there's no single amount. */
	private static final Pattern RANGE = Pattern.compile("^\\d+(?:\\.\\d+)?\\s*(?:-|to)\\s*\\d.*", Pattern.CASE_INSENSITIVE);

	/** Words read as the size (unit) when they follow the amount; compared in lower case without a final "." */
	private static final Set<String> UNITS = Set.of(
			"tsp", "tsps", "teaspoon", "teaspoons", "tbsp", "tbsps", "tbs", "tblsp", "tablespoon", "tablespoons",
			"cup", "cups", "g", "gram", "grams", "kg", "kilogram", "kilograms", "mg", "ml", "l", "litre", "litres",
			"liter", "liters", "cl", "dl", "lb", "lbs", "pound", "pounds", "oz", "ounce", "ounces",
			"pint", "pints", "quart", "quarts", "gallon", "gallons", "clove", "cloves", "pinch", "pinches",
			"dash", "dashes", "large", "medium", "small", "slice", "slices", "can", "cans", "tin", "tins",
			"handful", "handfuls", "bunch", "bunches", "sprig", "sprigs", "stick", "sticks", "packet", "packets",
			"package", "packages", "piece", "pieces", "leaf", "leaves", "cm", "inch", "inches", "jar", "jars",
			"bag", "bags", "head", "heads", "stalk", "stalks", "fillet", "fillets", "sheet", "sheets", "drop", "drops",
			"whole", "knob", "splash", "scoop", "scoops", "tub", "tubs", "bottle", "bottles", "box", "boxes");

	public static MealDbMeasure parse(String measure) {
		String text = measure == null ? "" : measure;
		for (Map.Entry<String, String> fraction : UNICODE_FRACTIONS.entrySet()) {
			text = text.replace(fraction.getKey(), fraction.getValue());
		}
		text = text.replaceAll("\\s+", " ").trim();
		if (text.isEmpty()) {
			return new MealDbMeasure(null, "", "");
		}
		Matcher matcher = AMOUNT.matcher(text);
		if (RANGE.matcher(text).matches() || !matcher.matches()) {
			return new MealDbMeasure(null, "", text);
		}
		BigDecimal amount = number(matcher.group(1));
		String rest = matcher.group(2).trim();
		if (amount == null) {
			return new MealDbMeasure(null, "", text);
		}
		String[] words = rest.split(" ", 2);
		String unit = words[0].toLowerCase().replaceAll("\\.$", "");
		if (!rest.isEmpty() && UNITS.contains(unit)) {
			return new MealDbMeasure(amount, unit, words.length > 1 ? words[1].trim() : "");
		}
		return new MealDbMeasure(amount, "", rest);
	}

	/** "2", "1.5", "3/4" or "1 1/2" as a number with at most 3 decimals; null if it can't be read. */
	private static BigDecimal number(String text) {
		BigDecimal total = BigDecimal.ZERO;
		for (String part : text.trim().split("\\s+")) {
			if (part.contains("/")) {
				String[] fraction = part.split("/");
				BigDecimal denominator = new BigDecimal(fraction[1]);
				if (denominator.signum() == 0) {
					return null;
				}
				total = total.add(new BigDecimal(fraction[0]).divide(denominator, 3, RoundingMode.HALF_UP));
			} else {
				total = total.add(new BigDecimal(part));
			}
		}
		return total.stripTrailingZeros().scale() < 0 ? total.setScale(0) : total.stripTrailingZeros();
	}
}
