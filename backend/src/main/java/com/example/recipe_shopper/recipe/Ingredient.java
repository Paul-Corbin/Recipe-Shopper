package com.example.recipe_shopper.recipe;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** One ingredient line, e.g. 1.5 | cloves | garlic | minced. Amount is null when left blank. */
@Embeddable
public class Ingredient {

	@Column(precision = 10, scale = 3)
	private BigDecimal amount;

	/** The unit or size, e.g. "cups", "cloves", "large". */
	@Column(length = 50)
	private String size;

	@Column(nullable = false)
	private String name;

	/** How it's prepared, e.g. "minced". */
	private String prep;

	protected Ingredient() {
	}

	public Ingredient(BigDecimal amount, String size, String name, String prep) {
		this.amount = amount;
		this.size = size;
		this.name = name;
		this.prep = prep;
	}

	public BigDecimal getAmount() { return amount; }
	public String getSize() { return size; }
	public String getName() { return name; }
	public String getPrep() { return prep; }
}
