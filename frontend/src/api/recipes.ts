import {apiRequest} from './client.ts'
import type {Recipe} from '../components/Recipe.ts'

// One page of results (PageResponse in the backend); page numbers start at 1
export interface Page<T> {
    items: T[];
    page: number;
    size: number;
    totalItems: number;
    totalPages: number;
}

// A recipe as the backend sends it for a card (RecipeSummary); inMyRecipes is null when signed out
export interface RecipeSummary {
    id: number;
    ownerId: number;
    name: string;
    description: string | null;
    imageUrl: string | null;
    prepMinutes: number | null;
    cookMinutes: number | null;
    servings: number | null;
    isPrivate: boolean;
    inMyRecipes: boolean | null;
}

// A whole recipe (RecipeDetail): the summary plus ingredients and steps
interface RecipeDetail {
    summary: RecipeSummary;
    ingredients: {amount: number | null, size: string | null, name: string, prep: string | null}[];
    steps: string[];
}

// Card footer: one line per time that was filled in
export function recipeFooter(prepMinutes: number | null | undefined, cookMinutes: number | null | undefined) {
    return [
        prepMinutes != null ? `Prep time: ${prepMinutes} mins.` : "",
        cookMinutes != null ? `Cook time: ${cookMinutes} mins.` : "",
    ].filter(Boolean).join("\n");
}

// The backend's recipe in the shape the cards use
export function toRecipe(summary: RecipeSummary): Recipe {
    return {
        id: String(summary.id),
        userId: String(summary.ownerId),
        name: summary.name,
        description: summary.description ?? "",
        img: summary.imageUrl ?? "",
        footer: recipeFooter(summary.prepMinutes, summary.cookMinutes),
        prepTime: summary.prepMinutes,
        cookTime: summary.cookMinutes,
        servings: summary.servings,
        isPrivate: summary.isPrivate,
        inMyRecipes: summary.inMyRecipes ?? undefined,
    };
}

// How recipe pages can be sorted: by recipe age (newest or oldest first) or by name (A to Z)
export type RecipeSort = "newest" | "oldest" | "name";

// Loads one page of recipes; search keeps those whose name contains it (any case)
export type RecipeLoader = (page: number, size: number, search: string, sort: RecipeSort) => Promise<Page<Recipe>>;

async function fetchPage(path: string, page: number, size: number, search: string, sort: RecipeSort): Promise<Page<Recipe>> {
    const params = new URLSearchParams({page: String(page), size: String(size), sort});
    if (search) params.set("search", search);
    const result = await apiRequest<Page<RecipeSummary>>(`${path}?${params}`);
    return {...result, items: result.items.map(toRecipe)};
}

// Every recipe (Home)
export const fetchRecipes: RecipeLoader = (page, size, search, sort) => fetchPage("/recipes", page, size, search, sort);

// The signed-in user's My Recipes: recipes they made plus others they added
export const fetchMyRecipes: RecipeLoader = (page, size, search, sort) => fetchPage("/recipes/mine", page, size, search, sort);

// Add any recipe to My Recipes, or take one out (the recipe itself stays)
export function addToMyRecipes(recipeId: string): Promise<void> {
    return apiRequest<void>(`/recipes/mine/${encodeURIComponent(recipeId)}`, {method: "PUT"});
}

export function removeFromMyRecipes(recipeId: string): Promise<void> {
    return apiRequest<void>(`/recipes/mine/${encodeURIComponent(recipeId)}`, {method: "DELETE"});
}

// One whole recipe, with ingredients and steps (its own page)
export async function fetchRecipe(recipeId: string): Promise<Recipe> {
    const detail = await apiRequest<RecipeDetail>(`/recipes/${encodeURIComponent(recipeId)}`);
    return {
        ...toRecipe(detail.summary),
        ingredients: detail.ingredients.map(i => ({amount: i.amount, size: i.size ?? "", name: i.name, prep: i.prep ?? ""})),
        steps: detail.steps,
    };
}

// Public/Private on your own recipe; returns the updated recipe
export async function setRecipePrivate(recipeId: string, isPrivate: boolean): Promise<Recipe> {
    return toRecipe(await apiRequest<RecipeSummary>(`/recipes/${encodeURIComponent(recipeId)}`,
        {method: "PATCH", body: {isPrivate}}));
}

// Deletes your own recipe for good (it also leaves every list it was in)
export function deleteRecipe(recipeId: string): Promise<void> {
    return apiRequest<void>(`/recipes/${encodeURIComponent(recipeId)}`, {method: "DELETE"});
}

// What New Recipe sends (CreateRecipeRequest in the backend); blank fields are null
export interface NewRecipeInput {
    name: string;
    description: string | null;
    prepMinutes: number | null;
    cookMinutes: number | null;
    servings: number | null;
    ingredients: {amount: number | null, size: string, name: string, prep: string}[];
    steps: string[];
    // New recipes are private (only for you) unless Public is chosen
    isPrivate: boolean;
}

// Pictures the backend accepts, and how big they can be
export const IMAGE_TYPES = ["image/jpeg", "image/png", "image/webp", "image/gif"];
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024;

// Saves a new recipe (owned by the signed-in user, added to their My Recipes, public) with an optional picture
export async function createRecipe(input: NewRecipeInput, image: File | null): Promise<Recipe> {
    const form = new FormData();
    form.append("recipe", new Blob([JSON.stringify(input)], {type: "application/json"}));
    if (image) form.append("image", image);
    return toRecipe(await apiRequest<RecipeSummary>("/recipes", {method: "POST", body: form}));
}
