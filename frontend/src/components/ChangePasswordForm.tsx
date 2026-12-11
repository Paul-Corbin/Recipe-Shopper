import {useState, type FormEvent} from 'react'
import {changePassword} from '../api/account.ts'
import '../styles/signin.css'

type ChangePasswordFormProps = {
    // Called after the backend saves the new password
    onChanged: () => void;
    // Closes the form
    onClose: () => void;
};

// Pop-up form for changing the password; uses the same panel styles as Signin (signin.css)
export const ChangePasswordForm = ({onChanged, onClose}: ChangePasswordFormProps) => {
    // Form fields and the error message (empty = no error)
    const [currentPassword, setCurrentPassword] = useState("");
    const [password, setPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [error, setError] = useState("");
    // True while the backend is saving, so the button can't be pressed twice
    const [submitting, setSubmitting] = useState(false);

    // Check the fields here, then change it with the backend; it checks the current password and
    // the new one (8 to 72 characters, different from the current one) and its message shows in red
    async function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!currentPassword || !password || !confirmPassword) {
            setError("Please fill in all fields...");
            return;
        }
        if (password !== confirmPassword) {
            setError("Passwords do not match...");
            return;
        }
        setError("");
        setSubmitting(true);
        try {
            await changePassword(currentPassword, password);
            onChanged();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't change your password. Please try again...");
            setSubmitting(false);
        }
    }

    return (
        // Dimmed layer with the form centered on top
        <div className="signin">
            <form className="wrapper" onSubmit={onSubmit} noValidate>
                {/* X button, top right, closes the panel */}
                <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>
                <h2 className="fw-bold text-center mb-4">Change Password</h2>

                <div className="mb-3">
                    <label htmlFor="change-password-current" className="form-label">Current Password</label>
                    <input id="change-password-current" type="password" className="form-control" autoComplete="current-password"
                           autoFocus value={currentPassword} onChange={e => setCurrentPassword(e.target.value)}/>
                </div>

                <div className="mb-3">
                    <label htmlFor="change-password" className="form-label">New Password</label>
                    <input id="change-password" type="password" className="form-control" autoComplete="new-password"
                           value={password} onChange={e => setPassword(e.target.value)}/>
                </div>

                <div className="mb-3">
                    <label htmlFor="change-password-confirm" className="form-label">Confirm Password</label>
                    <input id="change-password-confirm" type="password" className="form-control" autoComplete="new-password"
                           value={confirmPassword} onChange={e => setConfirmPassword(e.target.value)}/>
                </div>

                {/* Red error text, only shown when the form has a problem */}
                {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                <button type="submit" className="btn signin-button w-100" disabled={submitting}>
                    {submitting ? "Changing..." : "Change Password"}
                </button>
            </form>
        </div>
    )
}
