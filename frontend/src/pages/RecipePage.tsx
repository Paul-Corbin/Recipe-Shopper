import {useState} from 'react'
import RecipeList from '../components/RecipeList.tsx'
import Pager from '../components/Pager.tsx'
import type {Recipe} from '../components/Recipe.ts'

const PAGE_SIZE = 18;

// Recipe grid with a title search box and page buttons; fills itself from whatever recipes it's given
const RecipePage = ({recipes}: { recipes: Recipe[] }) => {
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

    return (
        // Full-width Bootstrap container with vertical padding
        <main className="container-fluid py-3">
            {/* Search by recipe title, centered above the grid */}
            <div className="input-group recipe-search mx-auto mb-3">
                <span className="input-group-text"><i className="bi bi-search"/></span>
                <input type="search" className="form-control" placeholder="Search recipes..." aria-label="Search recipes by title"
                       value={search} onChange={e => changeSearch(e.target.value)}/>
            </div>

            {recipes.length === 0
                ? <p className="text-center text-white-50">No recipes here yet.</p>
                : matches.length === 0
                ? <p className="text-center text-white-50">No recipes match "{search.trim()}".</p>
                : <RecipeList recipes={pageRecipes} />}
            <Pager page={page} pageCount={pageCount} onChange={changePage} />
        </main>
    )
}
export default RecipePage;
