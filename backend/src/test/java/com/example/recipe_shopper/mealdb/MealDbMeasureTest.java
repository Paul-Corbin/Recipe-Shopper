package com.example.recipe_shopper.mealdb;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MealDbMeasureTest {

	@ParameterizedTest(name = "\"{0}\" -> {1} | {2} | {3}")
	@CsvSource(delimiter = '|', nullValues = "null", value = {
			"2 tsp | 2 | tsp | ''",
			"3  tablespoons | 3 | tablespoons | ''",
			"600g | 600 | g | ''",
			"75 ml | 75 | ml | ''",
			"1 L | 1 | l | ''",
			"1 | 1 | '' | ''",
			"1/4 cup | 0.25 | cup | ''",
			"1 1/2 cups | 1.5 | cups | ''",
			"½ cup | 0.5 | cup | ''",
			"1½ cups | 1.5 | cups | ''",
			"1/3 cup | 0.333 | cup | ''",
			"1.5 tablespoon | 1.5 | tablespoon | ''",
			"2 Lbs | 2 | lbs | ''",
			"2 tbs chopped | 2 | tbs | chopped",
			"3 cloves Chopped | 3 | cloves | Chopped",
			"1 chopped | 1 | '' | chopped",
			"4 large | 4 | large | ''",
			"Juice of 1 | null | '' | Juice of 1",
			"To serve | null | '' | To serve",
			"2-3 | null | '' | 2-3",
			"' ' | null | '' | ''",
	})
	void splitsAmountSizeAndPrep(String measure, BigDecimal amount, String size, String prep) {
		MealDbMeasure parsed = MealDbMeasure.parse(measure);
		if (amount == null) {
			assertThat(parsed.amount()).isNull();
		} else {
			assertThat(parsed.amount()).isEqualByComparingTo(amount);
		}
		assertThat(parsed.size()).isEqualTo(size);
		assertThat(parsed.prep()).isEqualTo(prep);
	}
}
