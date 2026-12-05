import ListSection from '../components/ListSection.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'

// Discover Lists: every public list, laid out like My Lists but read-only
// (no privacy buttons and no New List, since these can belong to anyone)
const DiscoverLists = ({lists}: { lists: RecipeCollection[] }) => {
    return (
        <main className="container-fluid py-3">
            {lists.length === 0
                ? <p className="text-center text-white-50">No public lists yet.</p>
                : lists.map(list => (
                    <ListSection key={list.id} id={list.id} title={list.name} recipes={list.recipes}/>
                ))}
        </main>
    )
}
export default DiscoverLists;
