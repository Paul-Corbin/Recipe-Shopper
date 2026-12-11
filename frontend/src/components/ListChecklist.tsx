import {useEffect, useState} from 'react'
import {Link} from 'react-router-dom'
import {fetchListChoices, setRecipeInList, type ListChoice} from '../api/lists.ts'

type ListChecklistProps = {
    recipeId: string;
    // Called after the recipe is put in a list or taken out, so the page can reload
    onChange: () => void;
};

// The recipe preview's "Add to List" checklist: one checkbox per list of yours (Favorites first, then A to Z),
// ticked when the recipe is in it. Ticking or unticking saves right away.
const ListChecklist = ({recipeId, onChange}: ListChecklistProps) => {
    // Your lists (null while loading)
    const [choices, setChoices] = useState<ListChoice[] | null>(null);
    const [error, setError] = useState("");
    // The list being saved, so its checkbox can't be clicked twice
    const [savingId, setSavingId] = useState<number | null>(null);

    useEffect(() => {
        let current = true;
        fetchListChoices(recipeId)
            .then(found => { if (current) setChoices(found); })
            .catch(err => { if (current) setError(err instanceof Error ? err.message : "Couldn't load your lists..."); });
        return () => { current = false; };
    }, [recipeId]);

    async function toggle(choice: ListChoice) {
        const inList = !choice.containsRecipe;
        setSavingId(choice.id);
        setError("");
        try {
            await setRecipeInList(choice.id, recipeId, inList);
            setChoices(current => current?.map(c => c.id === choice.id ? {...c, containsRecipe: inList} : c) ?? null);
            onChange();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't save that. Please try again...");
        } finally {
            setSavingId(null);
        }
    }

    return (
        <div className="list-checklist mt-3">
            <p className="fw-bold small mb-2">Add to List</p>
            {error && <p className="text-danger small mb-2" role="alert">{error}</p>}
            {choices === null
                ? !error && <p className="small text-body-secondary mb-0">Loading your lists...</p>
                : choices.length === 0
                ? <p className="small text-body-secondary mb-0">
                      You don't have any lists yet. Make one with New List on <Link to="/lists">My Lists</Link>.
                  </p>
                : <ul className="list-unstyled mb-0">
                      {choices.map(choice => (
                          <li key={choice.id} className="form-check">
                              <input id={`list-choice-${choice.id}`} type="checkbox" className="form-check-input"
                                     checked={choice.containsRecipe} disabled={savingId === choice.id}
                                     onChange={() => toggle(choice)}/>
                              <label htmlFor={`list-choice-${choice.id}`} className="form-check-label text-break">
                                  {choice.isFavorites && <i className="bi bi-star-fill me-1" aria-label="Favorites"/>}
                                  {choice.name}
                                  {choice.isPrivate && <i className="bi bi-lock-fill ms-1 text-body-secondary" aria-label="Private"/>}
                              </label>
                          </li>
                      ))}
                  </ul>}
        </div>
    )
}
export default ListChecklist;
