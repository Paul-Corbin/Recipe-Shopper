import {useEffect, useState} from 'react'
import {Link, useParams} from 'react-router-dom'
import {fetchRecipe} from '../api/recipes.ts'
import type {Recipe, RecipeIngredient} from '../components/Recipe.ts'
import '../styles/recipe-preview.css'

// What the backend answered for this recipe id
type Result =
    | {id: string, recipe: Recipe}
    | {id: string, error: string};

// One ingredient as a line of text, e.g. "1.5 cloves garlic, minced"
function ingredientText({amount, size, name, prep}: RecipeIngredient) {
    const main = [amount ?? "", size, name].filter(part => part !== "").join(" ");
    return prep ? `${main}, ${prep}` : main;
}

// A recipe's own page (View Recipe): picture, description, times, ingredients and steps.
// Private recipes say "Recipe not found." to everyone but their owner.
const RecipeView = () => {
    const {recipeId = ""} = useParams();
    const [result, setResult] = useState<Result | null>(null);

    useEffect(() => {
        let current = true;
        fetchRecipe(recipeId)
            .then(recipe => { if (current) setResult({id: recipeId, recipe}); })
            .catch(err => {
                if (current) setResult({id: recipeId, error: err instanceof Error ? err.message : "Couldn't load this recipe..."});
            });
        return () => { current = false; };
    }, [recipeId]);

    // Still loading this id (an answer for another id doesn't count)
    if (!result || result.id !== recipeId) {
        return <main className="container py-4"><p className="text-center text-white-50">Loading recipe...</p></main>;
    }
    if ("error" in result) {
        return (
            <main className="container py-4 text-center">
                <p className="text-white-50">{result.error === "That recipe doesn't exist..." ? "Recipe not found." : result.error}</p>
                <Link to="/" className="link-light">Back to Discover Recipes</Link>
            </main>
        );
    }

    const {recipe} = result;
    const details = [recipe.footer, recipe.servings != null ? `Serves ${recipe.servings}.` : ""].filter(Boolean).join("\n");
    const ingredients = recipe.ingredients ?? [];
    const steps = recipe.steps ?? [];

    return (
        // Same panel look as the preview, as a page
        <main className="container py-4">
            <article className="recipe-preview bg-light rounded-4 mx-auto overflow-hidden" style={{maxWidth: 760}}>
                {recipe.img
                    ? <img src={recipe.img} alt={recipe.name} className="preview-image"/>
                    : <div className="preview-image no-image"><i className="bi bi-egg-fried"/></div>}
                <div className="preview-body">
                    <h1 className="fw-bold fs-3 text-break">
                        {recipe.isPrivate && <i className="bi bi-lock-fill me-2" aria-label="Private" title="Private"/>}
                        {recipe.name}
                    </h1>
                    {recipe.description && <p>{recipe.description}</p>}
                    {details && <p className="preview-times small text-secondary">{details}</p>}

                    <h2 className="fs-5 fw-bold mt-4">Ingredients</h2>
                    {ingredients.length
                        ? <ul>{ingredients.map((ingredient, i) => <li key={i}>{ingredientText(ingredient)}</li>)}</ul>
                        : <p className="text-secondary">No ingredients listed.</p>}

                    <h2 className="fs-5 fw-bold mt-4">Steps</h2>
                    {steps.length
                        ? <ol>{steps.map((step, i) => <li key={i} className="mb-2">{step}</li>)}</ol>
                        : <p className="text-secondary">No steps listed.</p>}
                </div>
            </article>
        </main>
    )
}
export default RecipeView;
