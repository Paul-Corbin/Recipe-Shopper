import {useEffect, useRef, useState, type ChangeEvent, type DragEvent, type FormEvent} from 'react'
import {useNavigate} from 'react-router-dom'
import {createRecipe, IMAGE_TYPES, MAX_IMAGE_BYTES} from '../api/recipes.ts'
import '../styles/new-recipe.css'

// One ingredient row, e.g. 1 1/2 | cloves | garlic | minced
// (amount is kept as typed text and turned into a number when saving)
type Ingredient = { id: number; amount: string; size: string; name: string; prep: string };
type IngredientField = "amount" | "size" | "name" | "prep";
type Step = { id: number; text: string };

// Unique ids so React can tell rows apart when one is removed
let nextId = 1;
const newIngredient = (): Ingredient => ({id: nextId++, amount: "", size: "", name: "", prep: ""});
const newStep = (): Step => ({id: nextId++, text: ""});

// Fractions offered in the amount box's dropdown (typing any amount still works)
const AMOUNT_CHOICES = ["1/8", "1/4", "1/3", "1/2", "2/3", "3/4", "1", "1 1/4", "1 1/3", "1 1/2", "1 2/3", "1 3/4", "2", "3", "4"];

// Single-character fractions some keyboards type (1/2, 1/3, 2/3, 1/4, 3/4, 1/8), as plain fractions
const FRACTION_CHARS: Record<string, string> = {
    "½": "1/2", "⅓": "1/3", "⅔": "2/3", "¼": "1/4", "¾": "3/4", "⅛": "1/8",
};

// Turns an amount like "2", "1.5", "3/4", "1 1/2", or "1" + the 1/2 character into a number.
// Empty gives null (no amount); anything else unreadable gives NaN.
function parseAmount(text: string): number | null {
    let value = text;
    for (const [char, fraction] of Object.entries(FRACTION_CHARS)) value = value.replace(char, ` ${fraction}`);
    value = value.trim();
    if (!value) return null;
    const match = value.match(/^(?:(\d+(?:\.\d+)?)|(?:(\d+)\s+)?(\d+)\/(\d+))$/);
    if (!match) return NaN;
    const [, decimal, whole, top, bottom] = match;
    if (decimal) return Number(decimal);
    if (Number(bottom) === 0) return NaN;
    return Number(whole ?? 0) + Number(top) / Number(bottom);
}
const isBadAmount = (text: string) => Number.isNaN(parseAmount(text));

// Makes a text box exactly as tall as its text (never shorter than its starting rows)
function growToFit(box: HTMLTextAreaElement) {
    box.style.height = "auto";
    box.style.height = `${box.scrollHeight + (box.offsetHeight - box.clientHeight)}px`;
}

// New Recipe page: title, description, image, times/servings, ingredients, and steps
// Number from a minutes/servings box; null when left blank
const toNumber = (text: string) => text.trim() === "" ? null : Number(text);

const NewRecipe = () => {
    const navigate = useNavigate();

    // Text fields
    const [title, setTitle] = useState("");
    const [description, setDescription] = useState("");

    // Times (minutes) and servings
    const [prepTime, setPrepTime] = useState("");
    const [cookTime, setCookTime] = useState("");
    const [servings, setServings] = useState("");
    // Private (only for you) unless Public is chosen, like New List
    const [visibility, setVisibility] = useState<"private" | "public">("private");

    // Ingredient and step rows; each starts with one empty row
    const [ingredients, setIngredients] = useState<Ingredient[]>(() => [newIngredient()]);
    const [steps, setSteps] = useState<Step[]>(() => [newStep()]);

    // Recipe image: the chosen file and a preview link for showing it
    const [image, setImage] = useState<{ file: File; preview: string } | null>(null);
    const [dragging, setDragging] = useState(false);
    const fileInput = useRef<HTMLInputElement>(null);

    const [error, setError] = useState("");
    // True while the backend is saving, so Save can't be pressed twice
    const [saving, setSaving] = useState(false);

    // Free the old preview link when the image changes or the page closes
    useEffect(() => {
        if (!image) return;
        return () => URL.revokeObjectURL(image.preview);
    }, [image]);

    // Keep only pictures the backend accepts (JPEG, PNG, WebP or GIF, 5 MB at most), with a preview link for showing them
    function pickImage(file: File | undefined) {
        if (!file) return;
        if (!IMAGE_TYPES.includes(file.type)) {
            setError("Pictures must be JPEG, PNG, WebP or GIF...");
            return;
        }
        if (file.size > MAX_IMAGE_BYTES) {
            setError("That picture is too big (5 MB at most)...");
            return;
        }
        setError("");
        setImage({file, preview: URL.createObjectURL(file)});
    }

    function onFileChosen(e: ChangeEvent<HTMLInputElement>) {
        pickImage(e.target.files?.[0]);
        e.target.value = "";
    }

    function onDrop(e: DragEvent) {
        e.preventDefault();
        setDragging(false);
        pickImage(e.dataTransfer.files[0]);
    }

    // Update one field of one ingredient or step row
    function updateIngredient(id: number, field: IngredientField, value: string) {
        setIngredients(rows => rows.map(row => row.id === id ? {...row, [field]: value} : row));
    }

    function updateStep(id: number, text: string) {
        setSteps(rows => rows.map(row => row.id === id ? {...row, text} : row));
    }

    // Save the recipe with the backend, then show it on Home (newest first, so it's at the top).
    // The backend checks the rest; its message shows in red if it refuses.
    async function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!title.trim()) {
            setError("Please enter a recipe title...");
            return;
        }
        if (ingredients.some(i => isBadAmount(i.amount))) {
            setError("Please fix the ingredient amounts outlined in red (like 2, 1.5, 3/4, or 1 1/2)...");
            return;
        }
        setError("");
        setSaving(true);
        try {
            await createRecipe({
                name: title.trim(),
                description: description.trim() || null,
                prepMinutes: toNumber(prepTime),
                cookMinutes: toNumber(cookTime),
                servings: toNumber(servings),
                // Rows without an ingredient name are left out, like empty steps
                ingredients: ingredients.filter(i => i.name.trim()).map(({amount, size, name, prep}) => ({
                    amount: parseAmount(amount),
                    size: size.trim(),
                    name: name.trim(),
                    prep: prep.trim(),
                })),
                steps: steps.map(s => s.text.trim()).filter(Boolean),
                isPrivate: visibility === "private",
            }, image?.file ?? null);
            navigate("/");
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't save the recipe. Please try again...");
            setSaving(false);
        }
    }

    return (
        // White panel with the form centered inside
        <main className="new-recipe-page py-4 px-3">
            <form className="new-recipe mx-auto" onSubmit={onSubmit} noValidate>
                {/* Big title field */}
                <input className="form-control form-control-lg title-input mb-3" placeholder="Recipe title"
                       aria-label="Recipe title" value={title} onChange={e => { setTitle(e.target.value); setError(""); }}/>

                {/* Smaller description field; grows taller as you type */}
                <textarea className="form-control auto-grow mb-4" rows={2} placeholder="Short description"
                          aria-label="Description" value={description}
                          onChange={e => { setDescription(e.target.value); growToFit(e.target); }}/>

                {/* Image, with the times and servings below it */}
                <div className="mb-4">
                    <div className="mb-4">
                        <h5 className="section-title">Image</h5>
                        {/* Click or drag an image onto the box */}
                        <div className={`image-drop${dragging ? " dragging" : ""}`} role="button" tabIndex={0}
                             aria-label="Add recipe image"
                             onClick={() => fileInput.current?.click()}
                             onKeyDown={e => (e.key === "Enter" || e.key === " ") && fileInput.current?.click()}
                             onDragOver={e => { e.preventDefault(); setDragging(true); }}
                             onDragLeave={() => setDragging(false)}
                             onDrop={onDrop}>
                            {image
                                ? <img src={image.preview} alt="Recipe preview"/>
                                : <>
                                    <i className="bi bi-image"/>
                                    <span className="small">Click or drop an image</span>
                                </>}
                        </div>
                        <input ref={fileInput} type="file" accept={IMAGE_TYPES.join(",")} className="d-none" onChange={onFileChosen}/>
                        {image && (
                            <button type="button" className="btn btn-link btn-sm text-danger p-0 mt-1 d-block mx-auto" onClick={() => setImage(null)}>
                                Remove image
                            </button>
                        )}
                    </div>

                    <div>
                        <h5 className="section-title">Details</h5>
                        {/* align-items-end keeps the boxes level when a label wraps to two lines */}
                        <div className="row g-2 align-items-end">
                            <div className="col-6 col-sm-3">
                                <label htmlFor="recipe-prep" className="form-label small text-secondary mb-1">Prep time (mins)</label>
                                <input id="recipe-prep" type="number" min="0" className="form-control"
                                       value={prepTime} onChange={e => setPrepTime(e.target.value)}/>
                            </div>
                            <div className="col-6 col-sm-3">
                                <label htmlFor="recipe-cook" className="form-label small text-secondary mb-1">Cook time (mins)</label>
                                <input id="recipe-cook" type="number" min="0" className="form-control"
                                       value={cookTime} onChange={e => setCookTime(e.target.value)}/>
                            </div>
                            <div className="col-6 col-sm-3">
                                <label htmlFor="recipe-servings" className="form-label small text-secondary mb-1">Servings</label>
                                <input id="recipe-servings" type="number" min="1" className="form-control"
                                       value={servings} onChange={e => setServings(e.target.value)}/>
                            </div>
                            {/* Private recipes are only for you; public ones show on Home for everyone.
                                Can be changed later from the recipe's preview */}
                            <div className="col-6 col-sm-3">
                                <label htmlFor="recipe-visibility" className="form-label small text-secondary mb-1">Visibility</label>
                                <select id="recipe-visibility" className="form-select"
                                        value={visibility} onChange={e => setVisibility(e.target.value as "private" | "public")}>
                                    <option value="private">Private</option>
                                    <option value="public">Public</option>
                                </select>
                            </div>
                        </div>
                    </div>
                </div>

                {/* Ingredients: amount (whole number, decimal, or fraction), size (tbsp, clove), ingredient, and prep style (chopped, divided) */}
                <h5 className="section-title">Ingredients</h5>
                {ingredients.map((ingredient, index) => (
                    <div key={ingredient.id} className="ingredient-row d-flex gap-2 mb-2">
                        {/* Amount: pick a fraction from the dropdown or type one (2, 1.5, 3/4, 1 1/2); red outline if unreadable */}
                        <input className={`form-control amount-input${isBadAmount(ingredient.amount) ? " is-invalid" : ""}`}
                               placeholder="Amt" list="amount-choices" autoComplete="off"
                               aria-label={`Ingredient ${index + 1} amount`}
                               value={ingredient.amount} onChange={e => { updateIngredient(ingredient.id, "amount", e.target.value); setError(""); }}/>
                        <input className="form-control size-input" placeholder="Size" aria-label={`Ingredient ${index + 1} size`}
                               value={ingredient.size} onChange={e => updateIngredient(ingredient.id, "size", e.target.value)}/>
                        <input className="form-control name-input" placeholder="Ingredient" aria-label={`Ingredient ${index + 1} name`}
                               value={ingredient.name} onChange={e => updateIngredient(ingredient.id, "name", e.target.value)}/>
                        <input className="form-control prep-input" placeholder="Prep style" aria-label={`Ingredient ${index + 1} prep style`}
                               value={ingredient.prep} onChange={e => updateIngredient(ingredient.id, "prep", e.target.value)}/>
                        <button type="button" className="btn btn-outline-secondary flex-shrink-0 remove-button" aria-label={`Remove ingredient ${index + 1}`}
                                disabled={ingredients.length === 1}
                                onClick={() => setIngredients(rows => rows.filter(row => row.id !== ingredient.id))}>
                            <i className="bi bi-x-lg"/>
                        </button>
                    </div>
                ))}
                {/* Shared list of fractions for every amount box */}
                <datalist id="amount-choices">
                    {AMOUNT_CHOICES.map(choice => <option key={choice} value={choice}/>)}
                </datalist>
                <button type="button" className="btn btn-link text-decoration-none add-button mb-4" onClick={() => setIngredients(rows => [...rows, newIngredient()])}>
                    <i className="bi bi-plus-lg me-1"/>Add ingredient
                </button>

                {/* Steps: numbered, each with a small text box */}
                <h5 className="section-title">Steps</h5>
                {steps.map((step, index) => (
                    <div key={step.id} className="d-flex gap-2 mb-2">
                        <div className="step-number">Step {index + 1}</div>
                        <textarea className="form-control" rows={2} placeholder="Explain this step"
                                  aria-label={`Step ${index + 1}`}
                                  value={step.text} onChange={e => updateStep(step.id, e.target.value)}/>
                        <button type="button" className="btn btn-outline-secondary flex-shrink-0 align-self-start" aria-label={`Remove step ${index + 1}`}
                                disabled={steps.length === 1}
                                onClick={() => setSteps(rows => rows.filter(row => row.id !== step.id))}>
                            <i className="bi bi-x-lg"/>
                        </button>
                    </div>
                ))}
                <button type="button" className="btn btn-link text-decoration-none add-button mb-4" onClick={() => setSteps(rows => [...rows, newStep()])}>
                    <i className="bi bi-plus-lg me-1"/>Add step
                </button>

                {/* Red error text, only shown when the form has a problem */}
                {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                <div className="text-end">
                    <button type="submit" className="btn recipe-button px-4" disabled={saving}>
                        {saving ? "Saving..." : "Save Recipe"}
                    </button>
                </div>
            </form>
        </main>
    )
}
export default NewRecipe;
