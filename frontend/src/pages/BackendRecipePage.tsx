import {useState, type ReactNode} from 'react'
import RecipeBrowser from '../components/RecipeBrowser.tsx'
import RecipePreview from '../components/RecipePreview.tsx'
import type {CurrentUser} from '../api/auth.ts'
import type {RecipeLoader, RecipeSort} from '../api/recipes.ts'
import type {Recipe} from '../components/Recipe.ts'
import {useBackendPage, useDebouncedSearch} from '../hooks/useBackendPage.ts'

// Recipes per page (the same everywhere)
const PAGE_SIZE = 18;

type BackendRecipePageProps = {
    // Loads one page from the backend, e.g. fetchRecipes (Home), fetchMyRecipes (My Recipes) or a list's recipes
    load: RecipeLoader;
    // Shown when there are no recipes at all (no search)
    emptyMessage: string;
    // The signed-in user (null = signed out), for the preview's buttons
    user: CurrentUser | null;
    // Optional button for the top left corner (a list's Private/Public or Save/Remove)
    cornerButton?: ReactNode;
};

// A recipe page filled from the backend, 18 at a time: Home, My Recipes and a list's own page.
// Searching, sorting and paging all happen on the backend. Clicking a recipe opens its preview.
const BackendRecipePage = ({load, emptyMessage, user, cornerButton}: BackendRecipePageProps) => {
    const [page, setPage] = useState(1);
    const [sort, setSort] = useState<RecipeSort>("newest");
    // A new search starts back on page 1
    const {search, setSearch, query} = useDebouncedSearch(() => setPage(1));
    const {loaded, error, firstLoad, reload} = useBackendPage(
        () => load(page, PAGE_SIZE, query, sort), `${page}|${query}|${sort}`);
    // The recipe whose preview is open (null = none)
    const [previewed, setPreviewed] = useState<Recipe | null>(null);

    // A new sort starts back on page 1
    function changeSort(newSort: RecipeSort) {
        setSort(newSort);
        setPage(1);
    }

    // Your recipe was deleted from its preview: close it and reload so its card goes away
    function onPreviewDelete() {
        setPreviewed(null);
        reload();
    }

    // A change saved in the preview: show it there, and reload the page so the cards match
    // (on My Recipes, a removed recipe leaves the grid; the preview stays open to add it back)
    function onPreviewChange(recipe: Recipe) {
        setPreviewed(recipe);
        reload();
    }

    // Switch page and jump back to the top
    function changePage(newPage: number) {
        setPage(newPage);
        window.scrollTo({top: 0});
    }

    let message: string | undefined;
    if (error) message = error;
    else if (firstLoad) message = "Loading recipes...";
    else if (loaded && loaded.totalItems === 0) message = query ? `No recipes match "${query}".` : emptyMessage;

    return (
        <>
            <RecipeBrowser search={search} onSearchChange={setSearch} recipes={loaded?.items ?? []}
                           page={page} pageCount={loaded?.totalPages ?? 0} onPageChange={changePage}
                           message={message} sort={sort} onSortChange={changeSort} onOpen={setPreviewed}
                           cornerButton={cornerButton}/>
            {error && (
                <div className="text-center">
                    <button type="button" className="btn btn-outline-light btn-sm" onClick={reload}>Try again</button>
                </div>
            )}
            {previewed && <RecipePreview recipe={previewed} user={user} onChange={onPreviewChange}
                                         onDelete={onPreviewDelete} onClose={() => setPreviewed(null)}/>}
        </>
    )
}
export default BackendRecipePage;
