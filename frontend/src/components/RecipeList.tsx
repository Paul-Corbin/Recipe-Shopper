import RecipeThumb from '../components/RecipeThumb.tsx'
import type {Recipe} from './Recipe.ts'

const RecipeList = ({recipes}: { recipes: Recipe[] }) => {
    return (
        <div className="row row-cols-2 row-cols-sm-3 row-cols-md-4 row-cols-lg-5 row-cols-xl-6 g-3 recipe-list">
            {recipes.map((recipe, index) => (
                <div className="col" key={`${recipe.id}-${index}`}>
                    <RecipeThumb {...recipe}/>
                </div>
            ))}
        </div>
    )
}
export default RecipeList
