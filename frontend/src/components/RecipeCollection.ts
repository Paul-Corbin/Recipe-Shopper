import type {Recipe} from './Recipe.ts'

// A named list of recipes, e.g. "Paul's Favorites"
export interface RecipeCollection {
    id: string;
    name: string;
    // True for the user's favorites list, which always shows first
    isFavorites?: boolean;
    recipes: Recipe[];
}
