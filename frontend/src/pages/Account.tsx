import {useState, type FormEvent} from 'react'
import type {CurrentUser} from '../api/auth.ts'
import {updateAccount} from '../api/account.ts'
import {ChangePasswordForm} from '../components/ChangePasswordForm.tsx'
import '../styles/account.css'

type AccountRowProps = {
    label: string;
    value: string;
    inputType?: string;
    // Checks a new value; returns an error message, or "" if it's fine
    validate?: (newValue: string) => string;
    // Called with the new value when Submit is clicked and it passes validate; saves it with the backend.
    // If it rejects, the error's message shows under the text box and the box stays open.
    onSave: (newValue: string) => Promise<void>;
};

// One account detail: label and current value on the left, Change button on the right.
// Change swaps the value for a text box (filled with the current value) and the button for Submit.
function AccountRow({label, value, inputType = "text", validate, onSave}: AccountRowProps) {
    const [editing, setEditing] = useState(false);
    const [draft, setDraft] = useState(value);
    const [error, setError] = useState("");
    // True while the backend is saving, so Submit can't be pressed twice
    const [saving, setSaving] = useState(false);
    const inputId = `account-${label.toLowerCase()}`;

    // Open the text box with the current value
    function startEditing() {
        setDraft(value);
        setError("");
        setEditing(true);
    }

    // Check the new value; if it's fine, save it and go back to showing it as text.
    // Unchanged: just close the text box.
    async function onSubmit(e: FormEvent) {
        e.preventDefault();
        const newValue = draft.trim();
        if (!newValue) return;
        if (newValue === value) {
            setEditing(false);
            return;
        }
        const problem = validate?.(newValue) ?? "";
        if (problem) {
            setError(problem);
            return;
        }
        setSaving(true);
        try {
            await onSave(newValue);
            setEditing(false);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't save. Please try again...");
        } finally {
            setSaving(false);
        }
    }

    return (
        <form className="d-flex align-items-center justify-content-between gap-3 py-3 border-bottom border-light border-opacity-25"
              onSubmit={onSubmit} noValidate>
            <div className="flex-grow-1 text-truncate">
                <label htmlFor={inputId} className="small text-white-50 d-block">{label}</label>
                {editing
                    ? <input id={inputId} type={inputType} className="form-control" autoFocus
                             value={draft} onChange={e => { setDraft(e.target.value); setError(""); }}
                             onKeyDown={e => e.key === "Escape" && setEditing(false)}/>
                    : <div id={inputId} className="fs-5 text-truncate">{value}</div>}
                {/* Red error text under the text box, only shown when Submit finds a problem */}
                {editing && error && <p className="account-error small text-wrap mt-1 mb-0" role="alert">{error}</p>}
            </div>
            {/* Separate keys make these two different buttons. Otherwise React reuses one button and
                flips it to type="submit" mid-click, so the click that opened the text box also submits it. */}
            {editing
                ? <button key="submit" type="submit" className="btn account-button flex-shrink-0" disabled={!draft.trim() || saving}>
                    {saving ? "Saving..." : "Submit"}
                  </button>
                : <button key="change" type="button" className="btn account-button flex-shrink-0" onClick={startEditing}>Change</button>}
        </form>
    )
}

// Email check: something@something.something, with no spaces
function checkEmail(email: string) {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ? "" : "Please enter a valid email...";
}

type AccountProps = {
    // The signed-in user, from the backend
    user: CurrentUser;
    // Called with the updated user after a change is saved, so the rest of the app sees it
    onUserChange: (user: CurrentUser) => void;
};

// Account page: current username and email, with buttons to change them or the password
const Account = ({user, onUserChange}: AccountProps) => {
    // Change Password form starts hidden; opened by the Change Password button
    const [showChangePassword, setShowChangePassword] = useState(false);
    // "Password changed." under the button after a change; cleared when the form opens again
    const [passwordChanged, setPasswordChanged] = useState(false);

    function openChangePassword() {
        setPasswordChanged(false);
        setShowChangePassword(true);
    }

    function onPasswordChanged() {
        setShowChangePassword(false);
        setPasswordChanged(true);
    }

    // Each Submit saves one field with the backend; it checks the new value isn't taken
    async function saveUsername(username: string) {
        onUserChange(await updateAccount({username}));
    }

    async function saveEmail(email: string) {
        onUserChange(await updateAccount({email}));
    }

    return (
        // On the app's dark background like the other pages; the details sit a little above the middle (see account.css)
        <main className="account-page d-flex flex-column py-5 px-3">
            <div className="account w-100 mx-auto">
                <h2 className="fw-bold text-center text-white border-bottom border-light border-opacity-25 pb-2 mb-0">Update Account</h2>

                <AccountRow label="Username" value={user.username} onSave={saveUsername}/>
                <AccountRow label="Email" value={user.email} inputType="email" validate={checkEmail} onSave={saveEmail}/>

                <div className="text-center mt-4">
                    <button type="button" className="btn account-button" onClick={openChangePassword}>
                        <i className="bi bi-key-fill me-2"/>Change Password
                    </button>
                    {passwordChanged && (
                        <p className="password-changed small mt-2 mb-0" role="status">
                            <i className="bi bi-check-circle-fill me-1"/>Password changed.
                        </p>
                    )}
                </div>
            </div>

            {showChangePassword && <ChangePasswordForm onChanged={onPasswordChanged} onClose={() => setShowChangePassword(false)}/>}
        </main>
    )
}
export default Account;
