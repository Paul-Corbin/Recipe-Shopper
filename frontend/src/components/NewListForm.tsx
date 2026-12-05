import {useState, type FormEvent} from 'react'
import '../styles/signin.css'

type NewListFormProps = {
    // Adds the new list
    onCreate: (name: string, isPrivate: boolean) => void;
    // Closes the form
    onClose: () => void;
};

// Pop-up form for starting a new recipe list; uses the same panel styles as Signin (signin.css)
export const NewListForm = ({onCreate, onClose}: NewListFormProps) => {
    // Form fields and the error message (empty = no error)
    const [name, setName] = useState("");
    const [visibility, setVisibility] = useState<"private" | "public">("private");
    const [error, setError] = useState("");

    // Check the name, then add the list and close the form
    function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!name.trim()) {
            setError("Please enter a list name...");
            return;
        }
        setError("");
        onCreate(name.trim(), visibility === "private");
        onClose();
    }

    return (
        // Dimmed layer with the form centered on top
        <div className="signin">
            <form className="wrapper" onSubmit={onSubmit} noValidate>
                {/* X button, top right, closes the panel */}
                <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>
                <h2 className="fw-bold text-center mb-4">New List</h2>

                <div className="mb-3">
                    <label htmlFor="new-list-name" className="form-label">List Name</label>
                    <input id="new-list-name" className="form-control" autoComplete="off"
                           value={name} onChange={e => setName(e.target.value)}/>
                </div>

                {/* Public or private dropdown */}
                <div className="mb-3">
                    <label htmlFor="new-list-visibility" className="form-label">Visibility</label>
                    <select id="new-list-visibility" className="form-select"
                            value={visibility} onChange={e => setVisibility(e.target.value as "private" | "public")}>
                        <option value="private">Private</option>
                        <option value="public">Public</option>
                    </select>
                </div>

                {/* Red error text, only shown when the form has a problem */}
                {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                <button type="submit" className="btn signin-button w-100">Create List</button>
            </form>
        </div>
    )
}
