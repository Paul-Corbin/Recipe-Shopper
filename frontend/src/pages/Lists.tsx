import ListSection from '../components/ListSection.tsx'
import {sampleFavorites} from '../data/sampleFavorites.ts'

// The user's recipe lists, one section each
const Lists = () => {
    return (
        <main className="container-fluid py-3">
            <ListSection title="Favorites" recipes={sampleFavorites}/>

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
