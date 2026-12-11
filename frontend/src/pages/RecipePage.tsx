import {useState, type ReactNode} from 'react'
import RecipeBrowser from '../components/RecipeBrowser.tsx'
import type {Recipe} from '../components/Recipe.ts'

const PAGE_SIZE = 18;

type RecipePageProps = {
    recipes: Recipe[];
    // Optional button for the top left corner
    cornerButton?: ReactNode;
};

// Recipe grid with a title search box and page buttons; fills itself from whatever recipes it's given
// (searching and paging happen here in the browser). Home uses DiscoverRecipes instead, which asks the backend.
const RecipePage = ({recipes, cornerButton}: RecipePageProps) => {
    // Search text; only recipes whose name contains it (any case) are shown
    const [search, setSearch] = useState("");
    const query = search.trim().toLowerCase();
    const matches = query ? recipes.filter(r => r.name.toLowerCase().includes(query)) : recipes;

    // Current page and the recipes shown on it
    const [page, setPage] = useState(1);
    const pageCount = Math.ceil(matches.length / PAGE_SIZE);
    const pageRecipes = matches.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

    // New search text starts back on page 1
    function changeSearch(text: string) {
        setSearch(text);
        setPage(1);
    }

    // Switch page and jump back to the top
    function changePage(newPage: number) {
        setPage(newPage);
        window.scrollTo({top: 0});
    }

    const message = recipes.length === 0 ? "No recipes here yet."
        : matches.length === 0 ? `No recipes match "${search.trim()}".`
        : undefined;

    return <RecipeBrowser search={search} onSearchChange={changeSearch} recipes={pageRecipes}
                          page={page} pageCount={pageCount} onPageChange={changePage}
                          message={message} cornerButton={cornerButton}/>;
}
export default RecipePage;
