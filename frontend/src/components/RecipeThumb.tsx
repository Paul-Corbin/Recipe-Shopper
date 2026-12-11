import '../styles/recipe-thumb.css'
import type {Recipe} from './Recipe.ts'

type RecipeThumbProps = Recipe & {
    // Click opens the recipe's preview; left out, clicking does nothing
    onOpen?: () => void;
};

const RecipeThumb = ({name, img, description, footer, isPrivate, onOpen}: RecipeThumbProps) => {
    return (
        // Bootstrap card, full height so cards in a row line up
        <button type="button" className="card recipe-thumb h-100 w-100 p-0 text-start" onClick={onOpen}>
            {/* Image with description overlay shown on hover */}
            <div className="position-relative w-100">
                {/* Photo, or an icon placeholder when there's no image */}
                {img
                    ? <img src={img} alt={name} className="card-img-top"/>
                    : <div className="card-img-top no-image"><i className="bi bi-egg-fried"/></div>}
                <div className="overlay p-2">
                    <p className="description mb-0">{description}</p>
                </div>
            </div>
            {/* Recipe name; a lock in front when it's private (only its owner sees it) */}
            <div className="card-body p-2 w-100">
                <h5 className="card-title name mb-0">
                    {isPrivate && <i className="bi bi-lock-fill me-1" aria-label="Private" title="Private"/>}{name}
                </h5>
            </div>
            {/* Prep/cook times across the bottom */}
            <div className="card-footer footer w-100 small">{footer}</div>
        </button>
    )
}
export default RecipeThumb;
