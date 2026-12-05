import {useState, type FormEvent} from 'react'
import {sampleUser} from '../data/sampleUser.ts'
import '../styles/signin.css'

type SigninProps = {
    // Switches to the sign-up panel
    onSwitchToSignup: () => void;
    // Called once the sign-in succeeds
    onSignedIn: () => void;
    // Closes the panel
    onClose: () => void;
};

export const Signin = ({onSwitchToSignup, onSignedIn, onClose}: SigninProps) => {
    // Form fields and the sign-in error message (empty = no error)
    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState("");

    // Sign in only if the username and password match the sample user (stand-in until the backend is ready)
    function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (username.trim() !== sampleUser.username || password !== sampleUser.password) {
            setError("Incorrect username or password...");
            return;
        }
        setError("");
        console.log("Sign in:", username);
        onSignedIn();
    }

    return (
        // Dimmed layer with the form centered on top
        <div className="signin">
            <form className="wrapper" onSubmit={onSubmit} noValidate>
                {/* X button, top right, closes the panel */}
                <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>
                <h2 className="fw-bold text-center mb-4">Welcome Back</h2>

                {/* Username with forgot link */}
                <div className="mb-3">
                    <label htmlFor="signin-username" className="form-label">Username</label>
                    <input id="signin-username" className="form-control" autoComplete="username"
                           value={username} onChange={e => setUsername(e.target.value)}/>
                    <button type="button" className="btn btn-link p-0 forgot" onClick={() => console.log("Forgot username clicked")}>
                        Forgot username?
                    </button>
                </div>

                {/* Password with forgot link */}
                <div className="mb-3">
                    <label htmlFor="signin-password" className="form-label">Password</label>
                    <input id="signin-password" type="password" className="form-control" autoComplete="current-password"
                           value={password} onChange={e => setPassword(e.target.value)}/>
                    <button type="button" className="btn btn-link p-0 forgot" onClick={() => console.log("Forgot password clicked")}>
                        Forgot password?
                    </button>
                </div>

                {/* Red error text, only shown when sign-in has a problem */}
                {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                <button type="submit" className="btn signin-button w-100">Sign in</button>

                {/* Sign up link, bottom right */}
                <p className="text-end small mt-2 mb-0">
                    New user?{" "}
                    <button type="button" className="btn btn-link p-0 align-baseline signup-link" onClick={onSwitchToSignup}>
                        Sign Up
                    </button>
                </p>
            </form>
        </div>
    )
}
