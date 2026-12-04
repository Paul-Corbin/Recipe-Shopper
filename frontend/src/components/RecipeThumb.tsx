import '../styles/recipe-thumb.css'
import type {Recipe} from './Recipe.ts'

const RecipeThumb = ({name, img, description, footer}: Recipe) => {
    return (
        // Bootstrap card, full height so cards in a row line up
        <button type="button" className="card recipe-thumb h-100 w-100 p-0 text-start">
            {/* Image with description overlay shown on hover */}
            <div className="position-relative w-100">
                <img src={img} alt={name} className="card-img-top"/>
                <div className="overlay p-2">
                    <p className="description mb-0">{description}</p>
                </div>
            </div>
            {/* Recipe name */}
            <div className="card-body p-2 w-100">
                <h5 className="card-title name mb-0">{name}</h5>
            </div>
            {/* Prep/cook times across the bottom */}
            <div className="card-footer footer w-100 small">{footer}</div>
        </button>
    )
}
export default RecipeThumb;
