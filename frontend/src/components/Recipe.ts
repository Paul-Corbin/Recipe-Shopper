// One ingredient of a recipe, e.g. 1.5 | cloves | garlic | minced (amount is null when left blank)
export interface RecipeIngredient {
    amount: number | null;
    size: string;
    name: string;
    prep: string;
}

export interface Recipe {
    id: string;
    name: string;
    description: string;
    footer: string;
    img: string;
    // The user who added the recipe (shows on their My Recipes page)
    userId?: string;
    // Filled in for recipes made on the New Recipe page; the sample recipes leave these out
    prepTime?: number | null;
    cookTime?: number | null;
    servings?: number | null;
    ingredients?: RecipeIngredient[];
    steps?: string[];
    // From the backend: private recipes only show to their owner
    isPrivate?: boolean;
    // From the backend, when signed in: whether it's in the signed-in user's My Recipes
    inMyRecipes?: boolean;
}
