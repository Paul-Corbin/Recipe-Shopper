import {useNavigate} from 'react-router-dom'
import RecipeRow from './RecipeRow.tsx'
import type {Recipe} from './Recipe.ts'

type ListSectionProps = {
    id: string;
    title: string;
    recipes: Recipe[];
    // Your own list: give these for the Private/Public button
    isPrivate?: boolean;
    onTogglePrivate?: () => void;
    // Someone else's list: give these for the Save/Remove button instead
    isSaved?: boolean;
    onToggleSaved?: () => void;
};

// One list on My Lists or Discover Lists: a Private/Public button (your lists) or Save/Remove button (other people's),
// then the bold title, with a light underline; a single centered row of fixed-width cards, and a matching light line underneath.
// Signed out, neither button is given, so the title stands alone.
const ListSection = ({id, title, recipes, isPrivate = false, onTogglePrivate, isSaved = false, onToggleSaved}: ListSectionProps) => {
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
                {/* Save adds the list to My Lists; Remove takes it off again */}
                {onToggleSaved && (
                    <button type="button" className={`btn btn-sm privacy-button flex-shrink-0${isSaved ? "" : " is-public"}`}
                            onClick={onToggleSaved}
                            aria-label={isSaved ? `Remove ${title} from My Lists` : `Save ${title} to My Lists`}>
                        <i className={`bi ${isSaved ? "bi-bookmark-dash" : "bi-bookmark-plus-fill"} me-1`}/>{isSaved ? "Remove" : "Save"}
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
