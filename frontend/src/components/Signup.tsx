import {useState, type FormEvent} from 'react'
import {signUp, type CurrentUser} from '../api/auth.ts'
import '../styles/signin.css'

type SignupProps = {
    // Switches back to the sign-in panel
    onSwitchToSignin: () => void;
    // Called once the new account is made, with the new user (the backend signs them in)
    onSignedIn: (user: CurrentUser) => void;
    // Closes the panel
    onClose: () => void;
};

// Uses the same panel styles as Signin (signin.css)
export const Signup = ({onSwitchToSignin, onSignedIn, onClose}: SignupProps) => {
    // Form fields and the sign-up error message (empty = no error)
    const [username, setUsername] = useState("");
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [error, setError] = useState("");
    // True while waiting for the server, so the button can't be pressed twice
    const [submitting, setSubmitting] = useState(false);

    // Check the fields here, then register with the backend; it checks the rest (username and email
    // not taken, valid email, password 8 to 72 characters) and its message shows in red
    async function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!username.trim() || !email.trim() || !password || !confirmPassword) {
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
            const user = await signUp(username.trim(), email.trim(), password);
            onSignedIn(user);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't sign up. Please try again...");
            setSubmitting(false);
        }
    }

    return (
        // Dimmed layer with the form centered on top
        <div className="signin">
            <form className="wrapper auth-panel" data-bs-theme="dark" onSubmit={onSubmit} noValidate>
                {/* X button, top right, closes the panel */}
                <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>
                <h2 className="fw-bold text-center mb-4">Create Account</h2>

                <div className="mb-3">
                    <label htmlFor="signup-username" className="form-label">Username</label>
                    <input id="signup-username" className="form-control" autoComplete="username"
                           value={username} onChange={e => setUsername(e.target.value)}/>
                </div>

                <div className="mb-3">
                    <label htmlFor="signup-email" className="form-label">Email</label>
                    <input id="signup-email" type="email" className="form-control" autoComplete="email"
                           value={email} onChange={e => setEmail(e.target.value)}/>
                </div>

                <div className="mb-3">
                    <label htmlFor="signup-password" className="form-label">Password</label>
                    <input id="signup-password" type="password" className="form-control" autoComplete="new-password"
                           value={password} onChange={e => setPassword(e.target.value)}/>
                </div>

                <div className="mb-3">
                    <label htmlFor="signup-confirm-password" className="form-label">Confirm Password</label>
                    <input id="signup-confirm-password" type="password" className="form-control" autoComplete="new-password"
                           value={confirmPassword} onChange={e => setConfirmPassword(e.target.value)}/>
                </div>

                {/* Red error text, only shown when sign-up has a problem */}
                {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                <button type="submit" className="btn signin-button w-100" disabled={submitting}>
                    {submitting ? "Signing up..." : "Sign up"}
                </button>

                {/* Sign in link, bottom right */}
                <p className="text-end small mt-2 mb-0">
                    Have an account?{" "}
                    <button type="button" className="btn btn-link p-0 align-baseline signup-link" onClick={onSwitchToSignin}>
                        Sign In
                    </button>
                </p>
            </form>
        </div>
    )
}
