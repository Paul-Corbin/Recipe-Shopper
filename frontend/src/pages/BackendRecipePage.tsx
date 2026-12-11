import {useEffect, useState} from 'react'
import RecipeBrowser from '../components/RecipeBrowser.tsx'
import RecipePreview from '../components/RecipePreview.tsx'
import type {CurrentUser} from '../api/auth.ts'
import type {Page, RecipeLoader, RecipeSort} from '../api/recipes.ts'
import type {Recipe} from '../components/Recipe.ts'

// Recipes per page (the same as the other recipe pages)
const PAGE_SIZE = 18;
// Wait this long after typing stops before searching, so each key press doesn't ask the backend
const SEARCH_DELAY_MS = 300;

// What the backend answered, and for which page and search, so an old answer is never shown for a new request
type Result =
    | {key: string, page: Page<Recipe>}
    | {key: string, error: string};

type BackendRecipePageProps = {
    // Loads one page from the backend, e.g. fetchRecipes (Home) or fetchMyRecipes (My Recipes).
    // Pass a function that stays the same between renders (like those), or it reloads every render.
    load: RecipeLoader;
    // Shown when there are no recipes at all (no search)
    emptyMessage: string;
    // The signed-in user (null = signed out), for the preview's buttons
    user: CurrentUser | null;
};

// A recipe page filled from the backend, 18 at a time: Home and My Recipes.
// Searching, sorting and paging all happen on the backend. Clicking a recipe opens its preview.
const BackendRecipePage = ({load, emptyMessage, user}: BackendRecipePageProps) => {
    // What's typed in the search box, and the search actually sent (after typing stops)
    const [search, setSearch] = useState("");
    const [query, setQuery] = useState("");
    const [page, setPage] = useState(1);
    const [sort, setSort] = useState<RecipeSort>("newest");
    const [result, setResult] = useState<Result | null>(null);
    // Bumped by "Try again", or after a change in the preview, to ask for the same page again
    const [attempt, setAttempt] = useState(0);
    // The recipe whose preview is open (null = none)
    const [previewed, setPreviewed] = useState<Recipe | null>(null);

    const requestKey = `${page}|${query}|${sort}|${attempt}`;

    // Typing stopped: search for the new text, from page 1
    useEffect(() => {
        const newQuery = search.trim();
        if (newQuery === query) return;
        const timer = setTimeout(() => {
            setQuery(newQuery);
            setPage(1);
        }, SEARCH_DELAY_MS);
        return () => clearTimeout(timer);
    }, [search, query]);

    // Ask the backend for the current page; an answer that arrives after the page, search or sort changed is dropped
    useEffect(() => {
        let current = true;
        load(page, PAGE_SIZE, query, sort)
            .then(found => { if (current) setResult({key: requestKey, page: found}); })
            .catch(err => {
                if (current) setResult({key: requestKey, error: err instanceof Error ? err.message : "Couldn't load recipes..."});
            });
        return () => { current = false; };
    }, [load, page, query, sort, requestKey]);

    // A new sort starts back on page 1
    function changeSort(newSort: RecipeSort) {
        setSort(newSort);
        setPage(1);
    }

    // A change saved in the preview: show it there, and reload the page so the cards match
    // (on My Recipes, a removed recipe leaves the grid; the preview stays open to add it back)
    function onPreviewChange(recipe: Recipe) {
        setPreviewed(recipe);
        setAttempt(a => a + 1);
    }

    // Switch page and jump back to the top
    function changePage(newPage: number) {
        setPage(newPage);
        window.scrollTo({top: 0});
    }

    // Until the answer for this page and search arrives, keep showing the last one (no flicker)
    const loaded = result && "page" in result ? result.page : null;
    const failed = result?.key === requestKey && "error" in result ? result.error : null;
    const firstLoad = result === null;

    let message: string | undefined;
    if (failed) message = failed;
    else if (firstLoad) message = "Loading recipes...";
    else if (loaded && loaded.totalItems === 0) message = query ? `No recipes match "${query}".` : emptyMessage;

    return (
        <>
            <RecipeBrowser search={search} onSearchChange={setSearch} recipes={loaded?.items ?? []}
                           page={page} pageCount={loaded?.totalPages ?? 0} onPageChange={changePage}
                           message={message} sort={sort} onSortChange={changeSort} onOpen={setPreviewed}/>
            {failed && (
                <div className="text-center">
                    <button type="button" className="btn btn-outline-light btn-sm" onClick={() => setAttempt(a => a + 1)}>
                        Try again
                    </button>
                </div>
            )}
            {previewed && <RecipePreview recipe={previewed} user={user} onChange={onPreviewChange}
                                         onClose={() => setPreviewed(null)}/>}
        </>
    )
}
export default BackendRecipePage;
