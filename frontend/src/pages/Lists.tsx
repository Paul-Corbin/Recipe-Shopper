import {useState} from 'react'
import ListSection from '../components/ListSection.tsx'
import {NewListForm} from '../components/NewListForm.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {sampleUser} from '../data/sampleUser.ts'

type ListsProps = {
    lists: RecipeCollection[];
    // Adds a new, empty list
    onAddList: (name: string, isPrivate: boolean) => void;
    // Flips a list between private and public
    onTogglePrivate: (listId: string) => void;
};

// The user's recipe lists, one section each
const Lists = ({lists, onAddList, onTogglePrivate}: ListsProps) => {
    // New List form starts hidden; opened by the New List button
    const [showNewList, setShowNewList] = useState(false);

    // Favorites always first; the rest keep their order
    const orderedLists = [...lists.filter(list => list.isFavorites), ...lists.filter(list => !list.isFavorites)];

    return (
        // position-relative lets the New List button sit in the corner
        <main className="container-fluid py-3 position-relative">
            {/* Opens the New List form; floats in the top right
                corner without taking up space, so the lists below don't move */}
            <div className="position-absolute top-0 end-0 mt-3 me-3">
                <button type="button" className="btn new-list-button" onClick={() => setShowNewList(true)}>
                    <i className="bi bi-plus-lg me-2"/>New List
                </button>
            </div>

            {orderedLists.map(list => (
                <ListSection key={list.id} id={list.id} title={list.name} recipes={list.recipes}
                             isPrivate={list.private}
                             // Only the list's owner gets the Private/Public button
                             onTogglePrivate={list.userId === sampleUser.id ? () => onTogglePrivate(list.id) : undefined}/>
            ))}

            {showNewList && <NewListForm onCreate={onAddList} onClose={() => setShowNewList(false)}/>}
        </main>
    )
}
export default Lists;
