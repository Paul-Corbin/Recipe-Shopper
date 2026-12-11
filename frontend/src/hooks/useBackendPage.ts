import {useEffect, useRef, useState} from 'react'
import type {Page} from '../api/recipes.ts'

// Wait this long after typing stops before searching, so each key press doesn't ask the backend
const SEARCH_DELAY_MS = 300;

// The search box text as it's typed, and the search actually sent (once typing stops).
// onQueryChange runs when the sent search changes (e.g. to go back to page 1).
export function useDebouncedSearch(onQueryChange: () => void) {
    const [search, setSearch] = useState("");
    const [query, setQuery] = useState("");
    const onChange = useRef(onQueryChange);
    useEffect(() => { onChange.current = onQueryChange; });

    useEffect(() => {
        const newQuery = search.trim();
        if (newQuery === query) return;
        const timer = setTimeout(() => {
            setQuery(newQuery);
            onChange.current();
        }, SEARCH_DELAY_MS);
        return () => clearTimeout(timer);
    }, [search, query]);

    return {search, setSearch, query, setQuery};
}

// What the backend answered, and for which request, so an old answer is never shown for a new request
type Result<T> =
    | {key: string, page: Page<T>}
    | {key: string, error: string};

// Loads one page from the backend whenever requestKey changes (it should name everything the request
// depends on, like page, search and sort). Until the new answer arrives, the last one stays (no flicker).
// reload() asks for the same page again, e.g. after a change or for "Try again".
export function useBackendPage<T>(fetchPage: () => Promise<Page<T>>, requestKey: string) {
    const [result, setResult] = useState<Result<T> | null>(null);
    const [attempt, setAttempt] = useState(0);
    const latestFetch = useRef(fetchPage);
    useEffect(() => { latestFetch.current = fetchPage; });

    const key = `${requestKey}|${attempt}`;
    useEffect(() => {
        let current = true;
        latestFetch.current()
            .then(page => { if (current) setResult({key, page}); })
            .catch(err => {
                if (current) setResult({key, error: err instanceof Error ? err.message : "Couldn't load this page..."});
            });
        return () => { current = false; };
    }, [key]);

    return {
        // The last page loaded (null until the first one arrives, or when the last request failed)
        loaded: result && "page" in result ? result.page : null,
        // The error for the current request, if it failed
        error: result?.key === key && "error" in result ? result.error : null,
        firstLoad: result === null,
        reload: () => setAttempt(a => a + 1),
    };
}
