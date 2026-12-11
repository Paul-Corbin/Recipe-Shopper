import type {ReactNode} from 'react'
import RecipeList from './RecipeList.tsx'
import Pager from './Pager.tsx'
import type {Recipe} from './Recipe.ts'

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
};

// The look of a recipe page: title search box, recipe grid (or a message) and page buttons.
// RecipePage fills it from recipes it's given; DiscoverRecipes fills it from the backend.
const RecipeBrowser = ({search, onSearchChange, recipes, page, pageCount, onPageChange, message, cornerButton}: RecipeBrowserProps) => {
    return (
        // Full-width Bootstrap container with vertical padding; position-relative lets a corner button sit in the top left
        <main className="container-fluid py-3 position-relative">
            {/* Optional button in the top left corner (a list's Private/Public or Save/Remove);
                floats without taking up space, like My Lists' New List button */}
            {cornerButton && <div className="position-absolute top-0 start-0 mt-3 corner-button">{cornerButton}</div>}

            {/* Search by recipe title, centered above the grid; with a corner button, narrow screens move it right (main.css) */}
            <div className={`input-group recipe-search mx-auto mb-3${cornerButton ? " beside-corner-button" : ""}`}>
                <span className="input-group-text"><i className="bi bi-search"/></span>
                <input type="search" className="form-control" placeholder="Search recipes..." aria-label="Search recipes by title"
                       value={search} onChange={e => onSearchChange(e.target.value)}/>
            </div>

            {message
                ? <p className="text-center text-white-50">{message}</p>
                : <RecipeList recipes={recipes}/>}
            <Pager page={page} pageCount={pageCount} onChange={onPageChange}/>
        </main>
    )
}
export default RecipeBrowser;
