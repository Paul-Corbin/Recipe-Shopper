package com.example.recipe_shopper.list;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies for {@link ListController}. */
public final class ListRequests {

	private ListRequests() {
	}

	/** New List: a name and whether it's private (left out means private, like the form's default). */
	public record CreateListRequest(
			@NotBlank(message = "Please enter a list name...")
			@Size(max = 255, message = "That list name is too long (255 characters at most)...")
			String name,
			Boolean isPrivate) {
	}

	/** Public/Private on the owner's own list. */
	public record UpdateListRequest(@NotNull(message = "Please say whether the list is private...") Boolean isPrivate) {
	}
}
