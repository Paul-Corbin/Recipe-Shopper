package com.example.recipe_shopper.api;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/**
 * One page of results. Page numbers start at 1, like the page buttons.
 * (Spring's own Page isn't sent as is: its JSON shape isn't guaranteed to stay the same.)
 */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

	public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
		return new PageResponse<>(page.getContent().stream().map(mapper).toList(),
				page.getNumber() + 1, page.getSize(), page.getTotalElements(), page.getTotalPages());
	}
}
