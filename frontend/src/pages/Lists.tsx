import ListSection from '../components/ListSection.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {sampleLists} from '../data/sampleLists.ts'

// The user's recipe lists, one section each
const Lists = () => {
    // Stand-in for API call
    const lists: RecipeCollection[] = sampleLists;

    // Favorites always first; the rest keep their order
    const orderedLists = [...lists.filter(list => list.isFavorites), ...lists.filter(list => !list.isFavorites)];

    return (
        // position-relative lets the New List button sit in the corner
        <main className="container-fluid py-3 position-relative">
            {/* Starts a new list (stand-in until lists can be created); floats in the top right
                corner without taking up space, so the lists below don't move */}
            <div className="position-absolute top-0 end-0 mt-3 me-3">
                <button type="button" className="btn new-list-button" onClick={() => console.log("New List clicked")}>
                    <i className="bi bi-plus-lg me-2"/>New List
                </button>
            </div>

            {orderedLists.map(list => (
                <ListSection key={list.id} title={list.name} recipes={list.recipes}/>
            ))}
        </main>
    )
}
export default Lists;
