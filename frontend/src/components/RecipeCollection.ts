import type {Recipe} from './Recipe.ts'

// A named list of recipes, e.g. "Paul's Favorites"
export interface RecipeCollection {
    id: string;
    name: string;
    recipes: Recipe[];
}
