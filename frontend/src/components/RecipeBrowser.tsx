import type {ReactNode} from 'react'
import RecipeList from './RecipeList.tsx'
import Pager from './Pager.tsx'
import type {Recipe} from './Recipe.ts'
import type {RecipeSort} from '../api/recipes.ts'

type RecipeBrowserProps = {
    // Search box text, and what to do when it changes
    search: string;
    onSearchChange: (text: string) => void;
    // The recipes on the current page
    recipes: Recipe[];
    page: number;
    pageCount: number;
    onPageChange: (page: number) => void;
    // Shown instead of the grid when there are no recipes to show (e.g. "No recipes here yet.")
    message?: string;
    // Optional button for the top left corner
    cornerButton?: ReactNode;
    // Optional sort menu beside the search box; left out, there's none
    sort?: RecipeSort;
    onSortChange?: (sort: RecipeSort) => void;
    // Click on a recipe card; left out, clicking does nothing
    onOpen?: (recipe: Recipe) => void;
};

// The look of a recipe page: title search box (with an optional sort menu), recipe grid (or a message)
// and page buttons. A light line runs under the search box and under the grid, like the lines on the Lists pages.
// BackendRecipePage fills it from the backend (Home, My Recipes and a list's own page).
const RecipeBrowser = ({search, onSearchChange, recipes, page, pageCount, onPageChange, message, cornerButton,
                           sort, onSortChange, onOpen}: RecipeBrowserProps) => {
    return (
        // Full-width Bootstrap container with vertical padding; position-relative lets a corner button sit in the top left
        <main className="container-fluid py-3 position-relative">
            {/* Optional button in the top left corner (a list's Private/Public or Save/Remove);
                floats without taking up space, like My Lists' New List button */}
            {cornerButton && <div className="position-absolute top-0 start-0 mt-3 corner-button">{cornerButton}</div>}

            {/* Search by recipe title, centered above the grid; with a corner button, narrow screens move it right (main.css).
                The line under it runs the full width */}
            <div className="border-bottom border-light border-opacity-25 pb-3 mb-3">
                <div className={`input-group recipe-search mx-auto${cornerButton ? " beside-corner-button" : ""}`}>
                    <span className="input-group-text"><i className="bi bi-search"/></span>
                    <input type="search" className="form-control" placeholder="Search recipes..." aria-label="Search recipes by title"
                           value={search} onChange={e => onSearchChange(e.target.value)}/>
                    {/* Sort by recipe age or by name */}
                    {sort && onSortChange && (
                        <select className="form-select flex-grow-0 w-auto" aria-label="Sort recipes"
                                value={sort} onChange={e => onSortChange(e.target.value as RecipeSort)}>
                            <option value="newest">Newest</option>
                            <option value="oldest">Oldest</option>
                            <option value="name">A to Z</option>
                        </select>
                    )}
                </div>
            </div>

            {/* The grid (or the message), with the line under it */}
            <div className="border-bottom border-light border-opacity-25 pb-3">
                {message
                    ? <p className="text-center text-white-50 mb-0">{message}</p>
                    : <RecipeList recipes={recipes} onOpen={onOpen}/>}
            </div>
            <Pager page={page} pageCount={pageCount} onChange={onPageChange}/>
        </main>
    )
}
export default RecipeBrowser;
