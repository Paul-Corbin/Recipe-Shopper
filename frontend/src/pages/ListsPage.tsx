import {useState} from 'react'
import ListSection from '../components/ListSection.tsx'
import {NewListForm} from '../components/NewListForm.tsx'
import Pager from '../components/Pager.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {sampleUser} from '../data/sampleUser.ts'

// Lists per page; with this many or fewer there's no search box or page buttons
const PAGE_SIZE = 10;

type ListsPageProps = {
    lists: RecipeCollection[];
    // Flips a list between private and public; when given (signed in), lists the user owns get the Private/Public button
    onTogglePrivate?: (listId: string) => void;
    // Other users' lists the signed-in user saved, and saves/removes one; when given (signed in),
    // lists the user doesn't own get the Save/Remove button
    savedListIds?: string[];
    onToggleSaved?: (listId: string) => void;
    // Adds a new, empty list; when given (signed in), the page has a New List button
    onAddList?: (name: string, isPrivate: boolean) => void;
};

// A page of recipe lists with a name search and page buttons; fills itself from whatever lists it's given.
// Used for both My Lists and Discover Lists, the same way RecipePage is used for My Recipes and Discover Recipes.
const ListsPage = ({lists, onTogglePrivate, savedListIds = [], onToggleSaved, onAddList}: ListsPageProps) => {
    // New List form starts hidden; opened by the New List button
    const [showNewList, setShowNewList] = useState(false);

    // Favorites always first; the rest keep their order
    const orderedLists = [...lists.filter(list => list.isFavorites), ...lists.filter(list => !list.isFavorites)];

    // Search text; only lists whose name contains it (any case) are shown
    const [search, setSearch] = useState("");
    const query = search.trim().toLowerCase();
    const matches = query ? orderedLists.filter(list => list.name.toLowerCase().includes(query)) : orderedLists;

    // Current page and the lists shown on it (Pager hides itself when there's only one page)
    const [page, setPage] = useState(1);
    const pageCount = Math.ceil(matches.length / PAGE_SIZE);
    const pageLists = matches.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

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

    // A new list goes right under Favorites, so clear the search and show page 1 where it is
    function addList(name: string, isPrivate: boolean) {
        onAddList?.(name, isPrivate);
        changeSearch("");
    }

    return (
        // position-relative lets the New List button sit in the corner
        <main className="container-fluid py-3 position-relative">
            {/* Opens the New List form; floats in the top right
                corner without taking up space, so the lists below don't move */}
            {onAddList && (
                <div className="position-absolute top-0 end-0 mt-3 me-3">
                    <button type="button" className="btn new-list-button" onClick={() => setShowNewList(true)}>
                        <i className="bi bi-plus-lg me-2"/>New List
                    </button>
                </div>
            )}

            {/* Search by list name, centered at the top; only needed once there's more than one page of lists.
                With a New List button, narrow screens move it left to make room (main.css) */}
            {lists.length > PAGE_SIZE && (
                <div className={`input-group recipe-search mx-auto mb-3${onAddList ? " beside-new-list" : ""}`}>
                    <span className="input-group-text"><i className="bi bi-search"/></span>
                    <input type="search" className="form-control" placeholder="Search lists..." aria-label="Search lists by name"
                           value={search} onChange={e => changeSearch(e.target.value)}/>
                </div>
            )}

            {lists.length === 0
                ? <p className="text-center text-white-50">No lists here yet.</p>
                : matches.length === 0
                ? <p className="text-center text-white-50">No lists match "{search.trim()}".</p>
                : pageLists.map(list => {
                    // The list's owner gets the Private/Public button; everyone else gets Save/Remove
                    const isOwn = list.userId === sampleUser.id;
                    return (
                        <ListSection key={list.id} id={list.id} title={list.name} recipes={list.recipes}
                                     isPrivate={list.private}
                                     onTogglePrivate={onTogglePrivate && isOwn ? () => onTogglePrivate(list.id) : undefined}
                                     isSaved={savedListIds.includes(list.id)}
                                     onToggleSaved={onToggleSaved && !isOwn ? () => onToggleSaved(list.id) : undefined}/>
                    );
                })}
            <Pager page={page} pageCount={pageCount} onChange={changePage}/>

            {showNewList && <NewListForm onCreate={addList} onClose={() => setShowNewList(false)}/>}
        </main>
    )
}
export default ListsPage;
