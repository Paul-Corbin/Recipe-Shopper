import RecipeList from '../components/RecipeList.tsx'
import type {Recipe} from '../components/Recipe.ts'
import {sampleRecipes} from '../data/sampleRecipes.ts'
const Home = () => {
    // Stand-in for API call
    const recipes: Recipe[] = sampleRecipes;
    return (
        // Full-width Bootstrap container with vertical padding
        <main className="container-fluid py-3">
            <RecipeList recipes={recipes} />
        </main>
    )
}
export default Home;