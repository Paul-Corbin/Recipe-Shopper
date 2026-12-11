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

// A recipe as the backend sends it for a card (RecipeSummary)
interface RecipeSummary {
    id: number;
    ownerId: number;
    name: string;
    description: string | null;
    imageUrl: string | null;
    prepMinutes: number | null;
    cookMinutes: number | null;
    servings: number | null;
}

// Card footer: one line per time that was filled in
export function recipeFooter(prepMinutes: number | null | undefined, cookMinutes: number | null | undefined) {
    return [
        prepMinutes != null ? `Prep time: ${prepMinutes} mins.` : "",
        cookMinutes != null ? `Cook time: ${cookMinutes} mins.` : "",
    ].filter(Boolean).join("\n");
}

// The backend's recipe in the shape the cards use
function toRecipe(summary: RecipeSummary): Recipe {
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
    };
}

// One page of all recipes, newest first; search keeps those whose name contains it (any case)
export async function fetchRecipes(page: number, size: number, search: string): Promise<Page<Recipe>> {
    const params = new URLSearchParams({page: String(page), size: String(size)});
    if (search) params.set("search", search);
    const result = await apiRequest<Page<RecipeSummary>>(`/recipes?${params}`);
    return {...result, items: result.items.map(toRecipe)};
}
