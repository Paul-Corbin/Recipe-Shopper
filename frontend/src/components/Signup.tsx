import {useState, type FormEvent} from 'react'
import '../styles/signin.css'

type SignupProps = {
    // Switches back to the sign-in panel
    onSwitchToSignin: () => void;
    // Called once the new account is made; signs the user in
    onSignedIn: () => void;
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

    // Check fields, then register (stand-in until the backend is ready)
    function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!username || !email || !password || !confirmPassword) {
            setError("Please fill in all fields...");
            return;
        }
        if (password !== confirmPassword) {
            setError("Passwords do not match...");
            return;
        }
        setError("");
        console.log("Sign up:", username, email);
        onSignedIn();
    }

    return (
        // Dimmed layer with the form centered on top
        <div className="signin">
            <form className="wrapper" onSubmit={onSubmit} noValidate>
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

                <button type="submit" className="btn signin-button w-100">Sign up</button>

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
