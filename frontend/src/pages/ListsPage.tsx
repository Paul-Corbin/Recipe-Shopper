import {useState} from 'react'
import ListSection from '../components/ListSection.tsx'
import {NewListForm} from '../components/NewListForm.tsx'
import Pager from '../components/Pager.tsx'
import RecipePreview from '../components/RecipePreview.tsx'
import ConfirmDialog from '../components/ConfirmDialog.tsx'
import type {Recipe} from '../components/Recipe.ts'
import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {listButtonProps} from '../components/listButtonProps.ts'
import type {CurrentUser} from '../api/auth.ts'
import {createList, deleteList, setListPrivate, setListSaved, type ListLoader} from '../api/lists.ts'
import {useBackendPage, useDebouncedSearch} from '../hooks/useBackendPage.ts'

// Lists per page; with this many or fewer (and no search) there's no search box or page buttons
const PAGE_SIZE = 10;

type ListsPageProps = {
    // Loads one page of lists from the backend: fetchMyLists (My Lists) or fetchPublicLists (Discover Lists)
    load: ListLoader;
    // The signed-in user (null = signed out): signed in, lists get their Private/Public or Save/Remove
    // buttons, the page gets the New List button, and recipe previews get their buttons
    user: CurrentUser | null;
};

// A page of recipe lists with a name search and page buttons, filled from the backend 10 at a time.
// Used for both My Lists and Discover Lists, the same way BackendRecipePage is used for My Recipes and Home.
const ListsPage = ({load, user}: ListsPageProps) => {
    const [page, setPage] = useState(1);
    // A new search starts back on page 1
    const {search, setSearch, query, setQuery} = useDebouncedSearch(() => setPage(1));
    const {loaded, error, firstLoad, reload} = useBackendPage(() => load(page, PAGE_SIZE, query), `${page}|${query}`);

    // New List form starts hidden; opened by the New List button
    const [showNewList, setShowNewList] = useState(false);
    // The recipe whose preview is open (null = none)
    const [previewed, setPreviewed] = useState<Recipe | null>(null);
    // A button's change failed (shown above the lists)
    const [actionError, setActionError] = useState("");
    // The list whose Delete was clicked, while asking to confirm (null = not asking)
    const [deleting, setDeleting] = useState<RecipeCollection | null>(null);

    // Runs a button's change with the backend, then reloads so the lists match
    async function change(action: () => Promise<unknown>) {
        setActionError("");
        try {
            await action();
            reload();
        } catch (err) {
            setActionError(err instanceof Error ? err.message : "Couldn't save that. Please try again...");
        }
    }

    const actions = user ? {
        userId: String(user.id),
        onTogglePrivate: (list: RecipeCollection) => change(() => setListPrivate(list.id, !list.private)),
        onToggleSaved: (list: RecipeCollection) => change(() => setListSaved(list.id, !list.isSaved)),
        onDelete: (list: RecipeCollection) => { setActionError(""); setDeleting(list); },
    } : {};

    // Delete confirmed: delete it with the backend, close the dialog and reload. Deleting the last list on
    // a later page goes back a page. If it fails, the dialog shows why and stays open.
    async function confirmDelete(list: RecipeCollection) {
        await deleteList(list.id);
        setDeleting(null);
        if (lists.length === 1 && page > 1) setPage(page - 1);
        else reload();
    }

    // Switch page and jump back to the top
    function changePage(newPage: number) {
        setPage(newPage);
        window.scrollTo({top: 0});
    }

    // Make the list with the backend; then clear the search and show page 1, where My Lists shows it.
    // Throws (keeping the form open with the message) if the backend refuses.
    async function addList(name: string, isPrivate: boolean) {
        await createList(name, isPrivate);
        setSearch("");
        setQuery("");
        setPage(1);
        reload();
    }

    // Your recipe was deleted from its preview: close it and reload so its card goes away
    function onPreviewDelete() {
        setPreviewed(null);
        reload();
    }

    // A change saved in a recipe's preview: show it there, and reload so the cards match
    function onPreviewChange(recipe: Recipe) {
        setPreviewed(recipe);
        reload();
    }

    const lists = loaded?.items ?? [];
    // The search box only shows once there's more than one page of lists (or a search is going)
    const showSearch = Boolean(search) || (loaded?.totalItems ?? 0) > PAGE_SIZE;

    let message: string | undefined;
    if (error) message = error;
    else if (firstLoad) message = "Loading lists...";
    else if (loaded && loaded.totalItems === 0) message = query ? `No lists match "${query}".` : "No lists here yet.";

    return (
        // position-relative lets the New List button sit in the corner
        <main className="container-fluid py-3 position-relative">
            {/* Opens the New List form; floats in the top right
                corner without taking up space, so the lists below don't move */}
            {user && (
                <div className="position-absolute top-0 end-0 mt-3 me-3">
                    <button type="button" className="btn new-list-button" onClick={() => setShowNewList(true)}>
                        <i className="bi bi-plus-lg me-2"/>New List
                    </button>
                </div>
            )}

            {/* Search by list name, centered at the top. With a New List button, narrow screens move it left (main.css) */}
            {showSearch && (
                <div className={`input-group recipe-search mx-auto mb-3${user ? " beside-new-list" : ""}`}>
                    <span className="input-group-text"><i className="bi bi-search"/></span>
                    <input type="search" className="form-control" placeholder="Search lists..." aria-label="Search lists by name"
                           value={search} onChange={e => setSearch(e.target.value)}/>
                </div>
            )}

            {actionError && <p className="text-center text-danger" role="alert">{actionError}</p>}

            {message
                ? <p className="text-center text-body-secondary">{message}</p>
                : lists.map(list => (
                    <ListSection key={list.id} id={list.id} recipes={list.recipes} onOpen={setPreviewed}
                                 {...listButtonProps(list, actions)}/>
                ))}
            {error && (
                <div className="text-center">
                    <button type="button" className="btn btn-app-outline btn-sm" onClick={reload}>Try again</button>
                </div>
            )}
            <Pager page={page} pageCount={loaded?.totalPages ?? 0} onChange={changePage}/>

            {deleting && (
                <ConfirmDialog title="Delete List?" confirmLabel="Delete List" busyLabel="Deleting..."
                               onConfirm={() => confirmDelete(deleting)} onCancel={() => setDeleting(null)}>
                    <p className="mb-2"><strong className="text-break">"{deleting.name}"</strong> will be deleted for good,
                        including from the My Lists of anyone who saved it.</p>
                    <p className="mb-0 small text-body-secondary">The recipes in it won't be deleted. This can't be undone.</p>
                </ConfirmDialog>
            )}
            {showNewList && <NewListForm onCreate={addList} onClose={() => setShowNewList(false)}/>}
            {previewed && <RecipePreview recipe={previewed} user={user} onChange={onPreviewChange}
                                         onDelete={onPreviewDelete} onClose={() => setPreviewed(null)}/>}
        </main>
    )
}
export default ListsPage;
