import type {Recipe} from './Recipe.ts'

// A named list of recipes, e.g. "Paul's Favorites" (ListSummary in the backend)
export interface RecipeCollection {
    id: string;
    name: string;
    // The user who owns the list, and their username
    userId: string;
    ownerUsername: string;
    // Private lists are only for their owner; public ones show on Discover Lists
    private: boolean;
    // True for the user's favorites list, which always shows first
    isFavorites: boolean;
    // Whether the signed-in user saved it to My Lists (undefined when signed out)
    isSaved?: boolean;
    // How many recipes in it the signed-in user can see
    recipeCount: number;
    // The first few of those, newest first, for the list's row of cards
    recipes: Recipe[];
}
