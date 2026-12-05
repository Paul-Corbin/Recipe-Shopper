import {useParams} from 'react-router-dom'
import RecipePage from './RecipePage.tsx'
import ListActionButton from '../components/ListActionButton.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {listButtonProps, type ListActions} from '../components/listButtonProps.ts'

// Besides the lists, takes the same saved lists and button handlers as the Lists pages (ListActions)
type ListPageProps = ListActions & {
    lists: RecipeCollection[];
};

// One recipe list's full page (opened by "See More"); same layout as Home, plus the list's
// Private/Public or Save/Remove button in the top left corner (signed in)
const ListPage = ({lists, ...actions}: ListPageProps) => {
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

    // Signed out there's no button, so nothing goes in the corner
    const buttonProps = listButtonProps(list, actions);
    const hasButton = Boolean(buttonProps.onTogglePrivate || buttonProps.onToggleSaved);

    // key resets the page number when switching between lists
    return <RecipePage key={list.id} recipes={list.recipes}
                       cornerButton={hasButton ? <ListActionButton {...buttonProps}/> : undefined}/>
}
export default ListPage;
