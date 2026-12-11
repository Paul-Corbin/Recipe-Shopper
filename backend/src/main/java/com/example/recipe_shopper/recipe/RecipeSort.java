package com.example.recipe_shopper.recipe;

import java.util.Locale;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import com.example.recipe_shopper.api.ApiException;

/** How recipe pages can be sorted: ?sort=newest (default), oldest or name. id breaks ties. */
public enum RecipeSort {
	NEWEST(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))),
	OLDEST(Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"))),
	/** A to Z, ignoring case. */
	NAME(Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id")));

	private final Sort sort;

	RecipeSort(Sort sort) {
		this.sort = sort;
	}

	public Sort sort() {
		return sort;
	}

	public static RecipeSort parse(String value) {
		try {
			return valueOf(value.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Sort must be newest, oldest or name.");
		}
	}
}
