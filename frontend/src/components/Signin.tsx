import {useState, type FormEvent} from 'react'
import {signIn, type CurrentUser} from '../api/auth.ts'
import '../styles/signin.css'

type SigninProps = {
    // Switches to the sign-up panel
    onSwitchToSignup: () => void;
    // Called once the sign-in succeeds, with the signed-in user
    onSignedIn: (user: CurrentUser) => void;
    // Closes the panel
    onClose: () => void;
};

type ForgotPanelProps = {
    title: string;
    // The one field this panel asks for
    label: string;
    inputId: string;
    inputType: string;
    autoComplete: string;
    // Optional extra check on the field; returns an error message, or "" if it's fine
    validate?: (value: string) => string;
    // Shown after submitting
    sentMessage: string;
    onBack: () => void;
    onClose: () => void;
};

// Email check: something@something.something, with no spaces
function checkEmail(email: string) {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) ? "" : "Please enter a valid email...";
}

// "Forgot ..." panel: asks for one field, then shows what happens next (stand-in until the backend is ready)
function ForgotPanel({title, label, inputId, inputType, autoComplete, validate, sentMessage, onBack, onClose}: ForgotPanelProps) {
    const [value, setValue] = useState("");
    const [error, setError] = useState("");
    const [sent, setSent] = useState(false);

    function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!value.trim()) {
            setError(`Please enter your ${label.toLowerCase()}...`);
            return;
        }
        const problem = validate?.(value.trim()) ?? "";
        if (problem) {
            setError(problem);
            return;
        }
        setError("");
        setSent(true);
        console.log(`${title} submitted`);
    }

    return (
        <form className="wrapper dark-panel" data-bs-theme="dark" onSubmit={onSubmit} noValidate>
            {/* X button, top right, closes the panel */}
            <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>
            <h2 className="fw-bold text-center mb-4">{title}</h2>

            {sent ? (
                <p className="mb-3" role="status">{sentMessage}</p>
            ) : (
                <>
                    <div className="mb-3">
                        <label htmlFor={inputId} className="form-label">{label}</label>
                        <input id={inputId} type={inputType} className="form-control" autoComplete={autoComplete} autoFocus
                               value={value} onChange={e => { setValue(e.target.value); setError(""); }}/>
                    </div>

                    {/* Red error text, only shown when the field is empty */}
                    {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                    <button type="submit" className="btn signin-button w-100">Submit</button>
                </>
            )}

            {/* Back to the sign-in form, bottom right */}
            <p className="text-end small mt-2 mb-0">
                <button type="button" className="btn btn-link p-0 align-baseline signup-link" onClick={onBack}>
                    Back to Sign in
                </button>
            </p>
        </form>
    )
}

export const Signin = ({onSwitchToSignup, onSignedIn, onClose}: SigninProps) => {
    // Which form is showing: sign in, or one of the "Forgot ..." panels
    const [view, setView] = useState<"signin" | "forgotUsername" | "forgotPassword">("signin");

    // Form fields and the sign-in error message (empty = no error)
    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const [keepSignedIn, setKeepSignedIn] = useState(false);
    const [error, setError] = useState("");
    // True while waiting for the server, so the button can't be pressed twice
    const [submitting, setSubmitting] = useState(false);

    // Ask the backend to sign in; it answers "Incorrect username or password..." when they don't match
    async function onSubmit(e: FormEvent) {
        e.preventDefault();
        if (!username.trim() || !password) {
            setError("Please enter your username and password...");
            return;
        }
        setError("");
        setSubmitting(true);
        try {
            const user = await signIn(username.trim(), password, keepSignedIn);
            onSignedIn(user);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't sign in. Please try again...");
            setSubmitting(false);
        }
    }

    // Forgot username asks for the email; forgot password asks for the username
    if (view === "forgotUsername") {
        return (
            <div className="signin">
                <ForgotPanel title="Forgot Username" label="Email" inputId="forgot-username-email"
                             inputType="email" autoComplete="email" validate={checkEmail}
                             sentMessage="If that email has an account, we'll send its username there."
                             onBack={() => setView("signin")} onClose={onClose}/>
            </div>
        )
    }
    if (view === "forgotPassword") {
        return (
            <div className="signin">
                <ForgotPanel title="Forgot Password" label="Username" inputId="forgot-password-username"
                             inputType="text" autoComplete="username"
                             sentMessage="If that username has an account, we'll email you a link to reset its password."
                             onBack={() => setView("signin")} onClose={onClose}/>
            </div>
        )
    }

    return (
        // Dimmed layer with the form centered on top
        <div className="signin">
            <form className="wrapper dark-panel" data-bs-theme="dark" onSubmit={onSubmit} noValidate>
                {/* X button, top right, closes the panel */}
                <button type="button" className="btn-close close-button" aria-label="Close" onClick={onClose}/>
                <h2 className="fw-bold text-center mb-4">Welcome Back</h2>

                {/* Username with forgot link */}
                <div className="mb-3">
                    <label htmlFor="signin-username" className="form-label">Username</label>
                    <input id="signin-username" className="form-control" autoComplete="username"
                           value={username} onChange={e => setUsername(e.target.value)}/>
                    <button type="button" className="btn btn-link p-0 forgot" onClick={() => setView("forgotUsername")}>
                        Forgot username?
                    </button>
                </div>

                {/* Password with forgot link */}
                <div className="mb-3">
                    <label htmlFor="signin-password" className="form-label">Password</label>
                    <input id="signin-password" type="password" className="form-control" autoComplete="current-password"
                           value={password} onChange={e => setPassword(e.target.value)}/>
                    <button type="button" className="btn btn-link p-0 forgot" onClick={() => setView("forgotPassword")}>
                        Forgot password?
                    </button>
                </div>

                {/* Keep me signed in: stay signed in after the browser closes (for two weeks); without it,
                    you stay signed in until the browser closes */}
                <div className="form-check mb-3">
                    <input id="signin-keep" type="checkbox" className="form-check-input keep-signed-in"
                           checked={keepSignedIn} onChange={e => setKeepSignedIn(e.target.checked)}/>
                    <label htmlFor="signin-keep" className="form-check-label">Keep me signed in</label>
                </div>

                {/* Red error text, only shown when sign-in has a problem */}
                {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                <button type="submit" className="btn signin-button w-100" disabled={submitting}>
                    {submitting ? "Signing in..." : "Sign in"}
                </button>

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
