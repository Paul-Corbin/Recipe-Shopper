import {useNavigate} from 'react-router-dom'
import RecipeRow from './RecipeRow.tsx'
import type {Recipe} from './Recipe.ts'

type ListSectionProps = {
    id: string;
    title: string;
    recipes: Recipe[];
    // Both given on My Lists, where you can flip a list between private and public;
    // left out on Discover Lists, which hides the button
    isPrivate?: boolean;
    onTogglePrivate?: () => void;
};

// One list on My Lists or Discover Lists: a Private/Public button (My Lists only), then the bold title,
// with a light underline; a single centered row of fixed-width cards, and a matching light line underneath
const ListSection = ({id, title, recipes, isPrivate = false, onTogglePrivate}: ListSectionProps) => {
    const navigate = useNavigate();

    return (
        <section className="mb-4 pb-3 border-bottom border-light border-opacity-25">
            <div className="d-flex align-items-center gap-3 border-bottom border-light border-opacity-25 pb-2 mb-3">
                {/* Shows the list's current setting; click to switch it */}
                {onTogglePrivate && (
                    <button type="button" className={`btn btn-sm privacy-button flex-shrink-0${isPrivate ? "" : " is-public"}`}
                            onClick={onTogglePrivate}
                            aria-label={`${title} is ${isPrivate ? "private" : "public"}; click to make it ${isPrivate ? "public" : "private"}`}>
                        <i className={`bi ${isPrivate ? "bi-lock-fill" : "bi-globe2"} me-1`}/>{isPrivate ? "Private" : "Public"}
                    </button>
                )}
                <h2 className="fw-bold text-white mb-0 text-truncate">{title}</h2>
            </div>
            {recipes.length === 0
                ? <p className="text-white-50 mb-0">No recipes in this list yet.</p>
                : <RecipeRow recipes={recipes} onSeeMore={() => navigate(`/lists/${id}`)}/>}
        </section>
    )
}
export default ListSection;
