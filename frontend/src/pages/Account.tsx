import {useState, type FormEvent} from 'react'
import type {CurrentUser} from '../api/auth.ts'
import {ChangePasswordForm} from '../components/ChangePasswordForm.tsx'
import '../styles/account.css'

type AccountRowProps = {
    label: string;
    value: string;
    inputType?: string;
    // Checks a new value; returns an error message, or "" if it's fine
    validate?: (newValue: string) => string;
    // Called with the new value when Submit is clicked and it passes validate
    onSave: (newValue: string) => void;
};

// One account detail: label and current value on the left, Change button on the right.
// Change swaps the value for a text box (filled with the current value) and the button for Submit.
function AccountRow({label, value, inputType = "text", validate, onSave}: AccountRowProps) {
    const [editing, setEditing] = useState(false);
    const [draft, setDraft] = useState(value);
    const [error, setError] = useState("");
    const inputId = `account-${label.toLowerCase()}`;

    // Open the text box with the current value
    function startEditing() {
        setDraft(value);
        setError("");
        setEditing(true);
    }

    // Check the new value; if it's fine, save it and go back to showing it as text
    function onSubmit(e: FormEvent) {
        e.preventDefault();
        const newValue = draft.trim();
        if (!newValue) return;
        const problem = validate?.(newValue) ?? "";
        if (problem) {
            setError(problem);
            return;
        }
        onSave(newValue);
        setEditing(false);
    }

    return (
        <form className="d-flex align-items-center justify-content-between gap-3 py-3 border-bottom border-dark border-opacity-25"
              onSubmit={onSubmit} noValidate>
            <div className="flex-grow-1 text-truncate">
                <label htmlFor={inputId} className="small text-secondary d-block">{label}</label>
                {editing
                    ? <input id={inputId} type={inputType} className="form-control" autoFocus
                             value={draft} onChange={e => { setDraft(e.target.value); setError(""); }}
                             onKeyDown={e => e.key === "Escape" && setEditing(false)}/>
                    : <div id={inputId} className="fs-5 text-truncate">{value}</div>}
                {/* Red error text under the text box, only shown when Submit finds a problem */}
                {editing && error && <p className="text-danger small text-wrap mt-1 mb-0" role="alert">{error}</p>}
            </div>
            {/* Separate keys make these two different buttons. Otherwise React reuses one button and
                flips it to type="submit" mid-click, so the click that opened the text box also submits it. */}
            {editing
                ? <button key="submit" type="submit" className="btn account-button flex-shrink-0" disabled={!draft.trim()}>Submit</button>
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
};

// Account page: current username and email, with buttons to change them or the password
const Account = ({user}: AccountProps) => {
    // Current details from the backend; Submit only updates them here until the backend can save changes
    const [username, setUsername] = useState(user.username);
    const [email, setEmail] = useState(user.email);
    // Change Password form starts hidden; opened by the Change Password button
    const [showChangePassword, setShowChangePassword] = useState(false);

    function saveUsername(newUsername: string) {
        setUsername(newUsername);
        console.log("Username changed:", newUsername);
    }

    function saveEmail(newEmail: string) {
        setEmail(newEmail);
        console.log("Email changed:", newEmail);
    }

    return (
        // White panel; the details sit a little above the middle (see account.css)
        <main className="account-page d-flex flex-column py-5 px-3">
            <div className="account w-100 mx-auto">
                <h2 className="fw-bold text-center border-bottom border-dark border-opacity-25 pb-2 mb-0">Update Account</h2>

                <AccountRow label="Username" value={username} onSave={saveUsername}/>
                <AccountRow label="Email" value={email} inputType="email" validate={checkEmail} onSave={saveEmail}/>

                <div className="text-center mt-4">
                    <button type="button" className="btn account-button" onClick={() => setShowChangePassword(true)}>
                        <i className="bi bi-key-fill me-2"/>Change Password
                    </button>
                </div>
            </div>

            {showChangePassword && <ChangePasswordForm onClose={() => setShowChangePassword(false)}/>}
        </main>
    )
}
export default Account;
