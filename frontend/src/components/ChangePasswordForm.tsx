import {useState, type FormEvent} from 'react'
import '../styles/signin.css'

type ChangePasswordFormProps = {
    // Closes the form
    onClose: () => void;
};

// Pop-up form for changing the password; uses the same panel styles as Signin (signin.css)
export const ChangePasswordForm = ({onClose}: ChangePasswordFormProps) => {
    // Form fields and the error message (empty = no error)
    const [password, setPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [error, setError] = useState("");

    // Check both passwords match, then change it (stand-in until the backend is ready)
    function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!password || !confirmPassword) {
            setError("Please fill in both fields...");
            return;
        }
        if (password !== confirmPassword) {
            setError("Passwords do not match...");
            return;
        }
        setError("");
        console.log("Password changed");
        onClose();
    }

    return (
        // Dimmed layer with the form centered on top
        <div className="signin">
            <form className="wrapper" onSubmit={onSubmit} noValidate>
                {/* X button, top right, closes the panel */}
                <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>
                <h2 className="fw-bold text-center mb-4">Change Password</h2>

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

                <button type="submit" className="btn signin-button w-100">Change Password</button>
            </form>
        </div>
    )
}
