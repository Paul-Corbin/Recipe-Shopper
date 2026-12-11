import {useEffect, useState} from 'react'
import RecipeBrowser from '../components/RecipeBrowser.tsx'
import {fetchRecipes, type Page} from '../api/recipes.ts'
import type {Recipe} from '../components/Recipe.ts'

// Recipes per page on Home (the same as the other recipe pages)
const PAGE_SIZE = 18;
// Wait this long after typing stops before searching, so each key press doesn't ask the backend
const SEARCH_DELAY_MS = 300;

// What the backend answered, and for which page and search, so an old answer is never shown for a new request
type Result =
    | {key: string, page: Page<Recipe>}
    | {key: string, error: string};

// Home (Discover Recipes): every recipe, newest first, 18 at a time from the backend;
// the search box searches recipe titles on the backend too
const DiscoverRecipes = () => {
    // What's typed in the search box, and the search actually sent (after typing stops)
    const [search, setSearch] = useState("");
    const [query, setQuery] = useState("");
    const [page, setPage] = useState(1);
    const [result, setResult] = useState<Result | null>(null);
    // Bumped by "Try again" to ask for the same page again
    const [attempt, setAttempt] = useState(0);

    const requestKey = `${page}|${query}|${attempt}`;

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

    // Ask the backend for the current page; an answer that arrives after the page or search changed is dropped
    useEffect(() => {
        let current = true;
        fetchRecipes(page, PAGE_SIZE, query)
            .then(found => { if (current) setResult({key: requestKey, page: found}); })
            .catch(err => {
                if (current) setResult({key: requestKey, error: err instanceof Error ? err.message : "Couldn't load recipes..."});
            });
        return () => { current = false; };
    }, [page, query, requestKey]);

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
    else if (loaded && loaded.totalItems === 0) message = query ? `No recipes match "${query}".` : "No recipes here yet.";

    return (
        <>
            <RecipeBrowser search={search} onSearchChange={setSearch} recipes={loaded?.items ?? []}
                           page={page} pageCount={loaded?.totalPages ?? 0} onPageChange={changePage}
                           message={message}/>
            {failed && (
                <div className="text-center">
                    <button type="button" className="btn btn-outline-light btn-sm" onClick={() => setAttempt(a => a + 1)}>
                        Try again
                    </button>
                </div>
            )}
        </>
    )
}
export default DiscoverRecipes;
