import {useEffect, useState} from 'react'
import {useNavigate} from 'react-router-dom'
import type {Recipe} from './Recipe.ts'
import type {CurrentUser} from '../api/auth.ts'
import {addToMyRecipes, deleteRecipe, removeFromMyRecipes, setRecipePrivate} from '../api/recipes.ts'
import ListChecklist from './ListChecklist.tsx'
import '../styles/signin.css'
import '../styles/recipe-preview.css'

type RecipePreviewProps = {
    recipe: Recipe;
    // The signed-in user (null = signed out): decides which buttons show
    user: CurrentUser | null;
    // Called with the recipe after a change is saved (My Recipes, Public/Private or a list)
    onChange: (recipe: Recipe) => void;
    // Called after your own recipe is deleted (the page closes the preview and reloads)
    onDelete: (recipe: Recipe) => void;
    onClose: () => void;
};

// Large preview of a recipe over a dimmed page (like the sign-in panel): picture, name, description and times,
// with Add to (or Remove from) My Recipes, Add to List (a checklist of your lists) and View Recipe.
// Your own recipes have Private/Public in place of the My Recipes button, and a trash can button at the end of
// the row that deletes the recipe (after asking).
// Closes with the X, Escape, or a click on the dimmed area.
const RecipePreview = ({recipe, user, onChange, onDelete, onClose}: RecipePreviewProps) => {
    const navigate = useNavigate();
    // True while the backend is saving, so buttons can't be pressed twice
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState("");
    // The Add to List checklist starts hidden; opened by its button
    const [showLists, setShowLists] = useState(false);
    // True while asking "Delete this recipe?"
    const [confirmingDelete, setConfirmingDelete] = useState(false);
    const isOwn = user !== null && recipe.userId === String(user.id);

    // Escape closes the preview
    useEffect(() => {
        function onKeyDown(e: KeyboardEvent) {
            if (e.key === "Escape") onClose();
        }
        document.addEventListener("keydown", onKeyDown);
        return () => document.removeEventListener("keydown", onKeyDown);
    }, [onClose]);

    // Runs one change with the backend; its message shows in red if it fails
    async function save(change: () => Promise<Recipe>) {
        setSaving(true);
        setError("");
        try {
            onChange(await change());
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't save that. Please try again...");
        } finally {
            setSaving(false);
        }
    }

    function toggleMyRecipes() {
        return save(async () => {
            if (recipe.inMyRecipes) await removeFromMyRecipes(recipe.id);
            else await addToMyRecipes(recipe.id);
            return {...recipe, inMyRecipes: !recipe.inMyRecipes};
        });
    }

    // Deletes the recipe after the confirmation; the preview stays open with the message if it fails
    async function confirmDelete() {
        setSaving(true);
        setError("");
        try {
            await deleteRecipe(recipe.id);
            onDelete(recipe);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't delete the recipe. Please try again...");
            setSaving(false);
        }
    }

    function togglePrivate() {
        if (saving) return;
        return save(() => setRecipePrivate(recipe.id, !recipe.isPrivate));
    }

    const details = [recipe.footer, recipe.servings != null ? `Serves ${recipe.servings}.` : ""].filter(Boolean).join("\n");

    return (
        // Dimmed layer; a click on it (not on the panel) closes the preview
        <div className="signin" onClick={e => { if (e.target === e.currentTarget) onClose(); }}>
            <div className="wrapper recipe-preview dark-panel" data-bs-theme="dark" role="dialog" aria-modal="true" aria-labelledby="recipe-preview-title">
                <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>

                {recipe.img
                    ? <img src={recipe.img} alt={recipe.name} className="preview-image"/>
                    : <div className="preview-image no-image"><i className="bi bi-egg-fried"/></div>}

                <div className="preview-body">
                    <h2 id="recipe-preview-title" className="fw-bold fs-4 mb-2 text-break">{recipe.name}</h2>

                    {recipe.description && <p className="mb-2">{recipe.description}</p>}
                    {details && <p className="preview-times small text-secondary mb-3">{details}</p>}

                    {/* Red error text, only shown when a change fails */}
                    {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                    {/* Asks before deleting; replaces the buttons until answered */}
                    {confirmingDelete ? (
                        <div className="delete-confirm" role="alertdialog" aria-labelledby="delete-confirm-text">
                            <p id="delete-confirm-text" className="mb-3">
                                <strong>Delete this recipe?</strong> It will be gone for good, including from
                                everyone's lists and My Recipes. This can't be undone.
                            </p>
                            <div className="d-flex flex-wrap gap-2">
                                <button type="button" className="btn btn-danger fw-bold flex-grow-1" disabled={saving}
                                        onClick={confirmDelete}>
                                    <i className="bi bi-trash3 me-2"/>{saving ? "Deleting..." : "Delete"}
                                </button>
                                <button type="button" className="btn preview-button outline flex-grow-1" disabled={saving}
                                        autoFocus onClick={() => setConfirmingDelete(false)}>
                                    Cancel
                                </button>
                            </div>
                        </div>
                    ) : (
                    <div className="d-flex flex-wrap gap-2">
                        {/* Your own recipe: Private/Public shows its current setting (outlined when private, orange
                            when public, like Add to List closed and open); click to switch it */}
                        {isOwn
                            ? <button type="button" className={`btn preview-button flex-grow-1${recipe.isPrivate ? " outline" : ""}`}
                                      disabled={saving} onClick={togglePrivate}
                                      aria-label={`This recipe is ${recipe.isPrivate ? "private" : "public"}; click to make it ${recipe.isPrivate ? "public" : "private"}`}>
                                  <i className={`bi ${recipe.isPrivate ? "bi-lock-fill" : "bi-globe2"} me-2`}/>
                                  {recipe.isPrivate ? "Private" : "Public"}
                              </button>
                            : user
                            ? <button type="button" className={`btn preview-button flex-grow-1${recipe.inMyRecipes ? " outline" : ""}`}
                                      disabled={saving} onClick={toggleMyRecipes}>
                                  <i className={`bi ${recipe.inMyRecipes ? "bi-dash-circle" : "bi-plus-circle-fill"} me-2`}/>
                                  {recipe.inMyRecipes ? "Remove from My Recipes" : "Add to My Recipes"}
                              </button>
                            : <p className="small text-secondary w-100 mb-1">Sign in to add this to My Recipes or your lists.</p>}
                        {user && (
                            <button type="button" className={`btn preview-button flex-grow-1${showLists ? "" : " outline"}`}
                                    aria-expanded={showLists} onClick={() => setShowLists(shown => !shown)}>
                                <i className="bi bi-list-check me-2"/>Add to List
                            </button>
                        )}
                        <button type="button" className="btn preview-button outline flex-grow-1"
                                onClick={() => navigate(`/recipes/${recipe.id}`)}>
                            <i className="bi bi-book me-2"/>View Recipe
                        </button>
                        {/* Square trash can at the end of the row; asks before deleting */}
                        {isOwn && (
                            <button type="button" className="btn delete-recipe-button" disabled={saving}
                                    aria-label="Delete recipe" title="Delete recipe"
                                    onClick={() => { setError(""); setConfirmingDelete(true); }}>
                                <i className="bi bi-trash3"/>
                            </button>
                        )}
                    </div>
                    )}

                    {user && showLists && !confirmingDelete && <ListChecklist recipeId={recipe.id} onChange={() => onChange(recipe)}/>}
                </div>
            </div>
        </div>
    )
}
export default RecipePreview;
