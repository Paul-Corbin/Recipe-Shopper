import {useState} from 'react'
import RecipeList from '../components/RecipeList.tsx'
import Pager from '../components/Pager.tsx'
import type {Recipe} from '../components/Recipe.ts'

const PAGE_SIZE = 18;

// Recipe grid with page buttons; fills itself from whatever recipes it's given
const RecipePage = ({recipes}: { recipes: Recipe[] }) => {
    // Current page and the recipes shown on it
    const [page, setPage] = useState(1);
    const pageCount = Math.ceil(recipes.length / PAGE_SIZE);
    const pageRecipes = recipes.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

    // Switch page and jump back to the top
    function changePage(newPage: number) {
        setPage(newPage);
        window.scrollTo({top: 0});
    }

    return (
        // Full-width Bootstrap container with vertical padding
        <main className="container-fluid py-3">
            <RecipeList recipes={pageRecipes} />
            <Pager page={page} pageCount={pageCount} onChange={changePage} />
        </main>
    )
}
export default RecipePage;
