import RecipeThumb from '../components/RecipeThumb.tsx'
import type {Recipe} from './Recipe.ts'

const RecipeList = ({recipes}: { recipes: Recipe[] }) => {
    return (
        // Responsive grid: 2 cards per row on phones, up to 6 on wide screens
        <div className="row row-cols-2 row-cols-sm-3 row-cols-md-4 row-cols-lg-5 row-cols-xl-6 g-3 recipe-list">
            {/* Index in key keeps it unique when ids repeat */}
            {recipes.map((recipe, index) => (
                <div className="col" key={`${recipe.id}-${index}`}>
                    <RecipeThumb {...recipe}/>
                </div>
            ))}
        </div>
    )
}
export default RecipeList
