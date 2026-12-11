import {apiRequest} from './client.ts'
import {toRecipe, type Page, type RecipeLoader, type RecipeSummary} from './recipes.ts'
import type {RecipeCollection} from '../components/RecipeCollection.ts'

// A list as the backend sends it (ListSummary); isSaved is null when signed out
interface ListSummary {
    id: number;
    ownerId: number;
    ownerUsername: string;
    name: string;
    isPrivate: boolean;
    isFavorites: boolean;
    isSaved: boolean | null;
    recipeCount: number;
    recipes: RecipeSummary[];
}

function toCollection(list: ListSummary): RecipeCollection {
    return {
        id: String(list.id),
        name: list.name,
        userId: String(list.ownerId),
        ownerUsername: list.ownerUsername,
        private: list.isPrivate,
        isFavorites: list.isFavorites,
        isSaved: list.isSaved ?? undefined,
        recipeCount: list.recipeCount,
        recipes: list.recipes.map(toRecipe),
    };
}

// Loads one page of lists; search keeps those whose name contains it (any case)
export type ListLoader = (page: number, size: number, search: string) => Promise<Page<RecipeCollection>>;

async function fetchListPage(path: string, page: number, size: number, search: string): Promise<Page<RecipeCollection>> {
    const params = new URLSearchParams({page: String(page), size: String(size)});
    if (search) params.set("search", search);
    const result = await apiRequest<Page<ListSummary>>(`${path}?${params}`);
    return {...result, items: result.items.map(toCollection)};
}

// Discover Lists: every public list, newest first
export const fetchPublicLists: ListLoader = (page, size, search) => fetchListPage("/lists", page, size, search);

// My Lists: your own lists (favorites first, then A to Z) and the public ones you saved
export const fetchMyLists: ListLoader = (page, size, search) => fetchListPage("/lists/mine", page, size, search);

const listPath = (listId: string) => `/lists/${encodeURIComponent(listId)}`;

// One list's details, for its own page
export async function fetchList(listId: string): Promise<RecipeCollection> {
    return toCollection(await apiRequest<ListSummary>(listPath(listId)));
}

// A loader for one list's recipes, for its own page (same search, sort and paging as the recipe pages)
export function listRecipesLoader(listId: string): RecipeLoader {
    return async (page, size, search, sort) => {
        const params = new URLSearchParams({page: String(page), size: String(size), sort});
        if (search) params.set("search", search);
        const result = await apiRequest<Page<RecipeSummary>>(`${listPath(listId)}/recipes?${params}`);
        return {...result, items: result.items.map(toRecipe)};
    };
}

// New List: an empty list owned by the signed-in user
export async function createList(name: string, isPrivate: boolean): Promise<RecipeCollection> {
    return toCollection(await apiRequest<ListSummary>("/lists", {method: "POST", body: {name, isPrivate}}));
}

// Public/Private on your own list
export async function setListPrivate(listId: string, isPrivate: boolean): Promise<RecipeCollection> {
    return toCollection(await apiRequest<ListSummary>(listPath(listId), {method: "PATCH", body: {isPrivate}}));
}

// Deletes one of your lists for good (it also leaves the My Lists of everyone who saved it; its recipes stay)
export function deleteList(listId: string): Promise<void> {
    return apiRequest<void>(listPath(listId), {method: "DELETE"});
}

// Save someone else's public list to My Lists, or take it off again
export function setListSaved(listId: string, saved: boolean): Promise<void> {
    return apiRequest<void>(`${listPath(listId)}/saved`, {method: saved ? "PUT" : "DELETE"});
}

// One of your own lists in a recipe's "Add to List" checklist, and whether the recipe is in it
export interface ListChoice {
    id: number;
    name: string;
    isPrivate: boolean;
    isFavorites: boolean;
    containsRecipe: boolean;
}

// All your own lists (Favorites first, then A to Z), each saying whether this recipe is in it
export function fetchListChoices(recipeId: string): Promise<ListChoice[]> {
    return apiRequest<ListChoice[]>(`/lists/mine/for-recipe/${encodeURIComponent(recipeId)}`);
}

// Put a recipe in one of your lists, or take it out (the recipe itself stays)
export function setRecipeInList(listId: number, recipeId: string, inList: boolean): Promise<void> {
    return apiRequest<void>(`/lists/${listId}/recipes/${encodeURIComponent(recipeId)}`,
        {method: inList ? "PUT" : "DELETE"});
}
