import type {ComponentProps} from 'react'
import {useNavigate} from 'react-router-dom'
import RecipeRow from './RecipeRow.tsx'
import ListActionButton from './ListActionButton.tsx'
import type {Recipe} from './Recipe.ts'

// Besides these, takes the Private/Public or Save/Remove button's props (ListActionButton)
type ListSectionProps = ComponentProps<typeof ListActionButton> & {
    id: string;
    recipes: Recipe[];
    // Click on a recipe card (opens its preview)
    onOpen?: (recipe: Recipe) => void;
};

// One list on My Lists or Discover Lists: a Private/Public button (your lists) or Save/Remove button (other people's),
// then the bold title, with a light underline; a single centered row of fixed-width cards, and a matching light line underneath.
// Signed out, neither button is given, so the title stands alone.
const ListSection = ({id, recipes, onOpen, ...buttonProps}: ListSectionProps) => {
    const navigate = useNavigate();

    return (
        <section className="mb-4 pb-3 border-bottom border-light border-opacity-25">
            <div className="d-flex align-items-center gap-3 border-bottom border-light border-opacity-25 pb-2 mb-3">
                <ListActionButton {...buttonProps}/>
                <h2 className="fw-bold text-white mb-0 text-truncate">{buttonProps.title}</h2>
            </div>
            {recipes.length === 0
                ? <p className="text-white-50 mb-0">No recipes in this list yet.</p>
                : <RecipeRow recipes={recipes} onOpen={onOpen} onSeeMore={() => navigate(`/lists/${id}`)}/>}
        </section>
    )
}
export default ListSection;
