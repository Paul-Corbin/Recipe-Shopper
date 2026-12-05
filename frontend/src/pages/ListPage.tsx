import {useParams} from 'react-router-dom'
import RecipePage from './RecipePage.tsx'
import {sampleLists} from '../data/sampleLists.ts'

// One recipe list's full page (opened by "See More"); same layout as Home
const ListPage = () => {
    const {listId} = useParams();

    // Stand-in for API call
    const list = sampleLists.find(l => l.id === listId);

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
