import type {Recipe} from './Recipe.ts'

// A named list of recipes, e.g. "Paul's Favorites"
export interface RecipeCollection {
    id: string;
    name: string;
    // The user who owns the list
    userId: string;
    // Private lists are only for their owner; public ones can be shared
    private: boolean;
    // True for the user's favorites list, which always shows first
    isFavorites?: boolean;
    recipes: Recipe[];
}
