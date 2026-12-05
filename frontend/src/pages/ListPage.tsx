import {useParams} from 'react-router-dom'
import RecipePage from './RecipePage.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'

// One recipe list's full page (opened by "See More"); same layout as Home
const ListPage = ({lists}: { lists: RecipeCollection[] }) => {
    const {listId} = useParams();

    // Stand-in for API call
    const list = lists.find(l => l.id === listId);

    if (!list) {
        return (
            <main className="container-fluid py-3 text-white">
                <p>List not found.</p>
            </main>
        )
    }

    // key resets the page number when switching between lists
    return <RecipePage key={list.id} recipes={list.recipes}/>
}
export default ListPage;
