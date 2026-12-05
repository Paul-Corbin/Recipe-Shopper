import ListSection from '../components/ListSection.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {sampleLists} from '../data/sampleLists.ts'

// The user's recipe lists, one section each
const Lists = () => {
    // Stand-in for API call
    const lists: RecipeCollection[] = sampleLists;

    return (
        <main className="container-fluid py-3">
            {lists.map(list => (
                <ListSection key={list.id} title={list.name} recipes={list.recipes}/>
            ))}

            {/* Starts a new list (stand-in until lists can be created) */}
            <div className="text-center">
                <button type="button" className="btn new-list-button" onClick={() => console.log("New List clicked")}>
                    <i className="bi bi-plus-lg me-2"/>New List
                </button>
            </div>
        </main>
    )
}
export default Lists;
