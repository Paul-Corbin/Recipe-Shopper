import {useState, type FormEvent} from 'react'
import {sampleUser} from '../data/sampleUser.ts'
import '../styles/account.css'

type AccountRowProps = {
    label: string;
    value: string;
    inputType?: string;
    // Called with the new value when Submit is clicked
    onSave: (newValue: string) => void;
};

// One account detail: label and current value on the left, Change button on the right.
// Change swaps the value for a text box (filled with the current value) and the button for Submit.
function AccountRow({label, value, inputType = "text", onSave}: AccountRowProps) {
    const [editing, setEditing] = useState(false);
    const [draft, setDraft] = useState(value);
    const inputId = `account-${label.toLowerCase()}`;

    // Open the text box with the current value
    function startEditing() {
        setDraft(value);
        setEditing(true);
    }

    // Save the new value and go back to showing it as text
    function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!draft.trim()) return;
        onSave(draft.trim());
        setEditing(false);
    }

    return (
        <form className="d-flex align-items-center justify-content-between gap-3 py-3 border-bottom border-dark border-opacity-25"
              onSubmit={onSubmit} noValidate>
            <div className="flex-grow-1 text-truncate">
                <label htmlFor={inputId} className="small text-secondary d-block">{label}</label>
                {editing
                    ? <input id={inputId} type={inputType} className="form-control" autoFocus
                             value={draft} onChange={e => setDraft(e.target.value)}
                             onKeyDown={e => e.key === "Escape" && setEditing(false)}/>
                    : <div id={inputId} className="fs-5 text-truncate">{value}</div>}
            </div>
            {editing
                ? <button type="submit" className="btn account-button flex-shrink-0" disabled={!draft.trim()}>Submit</button>
                : <button type="button" className="btn account-button flex-shrink-0" onClick={startEditing}>Change</button>}
        </form>
    )
}

// Account page: current username and email, with buttons to change them or the password
const Account = () => {
    // Current details (stand-in for API call); Submit updates them here until the backend is ready
    const [username, setUsername] = useState(sampleUser.username);
    const [email, setEmail] = useState(sampleUser.email);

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
                <AccountRow label="Email" value={email} inputType="email" onSave={saveEmail}/>

                <div className="text-center mt-4">
                    {/* Stand-in until the password form and backend are ready */}
                    <button type="button" className="btn account-button" onClick={() => console.log("Change password clicked")}>
                        <i className="bi bi-key-fill me-2"/>Change Password
                    </button>
                </div>
            </div>
        </main>
    )
}
export default Account;
