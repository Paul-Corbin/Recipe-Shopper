import {useEffect, useState} from "react";
import {Link, matchPath, useLocation, useNavigate} from "react-router-dom";
import {Signin} from "./Signin.tsx";
import {Signup} from "./Signup.tsx";
import ThemeToggle from "./ThemeToggle.tsx";
import type {CurrentUser} from "../api/auth.ts";
import type {Theme} from "../theme.ts";
import {SIGNED_OUT_EVENT} from "../api/client.ts";

type MenuItemProps = {
    icon: string;
    label: string;
    onClick: () => void;
};

// Side menu entry; data-bs-dismiss closes the menu on click
function MenuItem({icon, label, onClick}: MenuItemProps) {
    return (
        <li className="nav-item">
            <button
                type="button"
                className="nav-link w-100 text-start d-flex align-items-center gap-3"
                data-bs-dismiss="offcanvas"
                onClick={onClick}
            >
                <i className={icon}/>
                <span>{label}</span>
            </button>
        </li>
    );
}

// Side menu title for each page; a single list's page shows that list's name, anything else "Menu"
const PAGE_TITLES: Record<string, string> = {
    "/": "Discover Recipes",
    "/account": "My Account",
    "/my-recipes": "My Recipes",
    "/lists": "My Lists",
    "/discover-lists": "Discover Lists",
    "/new-recipe": "New Recipe",
};

type MenuProps = {
    // Signed-in state lives in App so the page guards can use it too
    signedIn: boolean;
    // Sign-in or sign-up succeeded, with the signed-in user
    onSignIn: (user: CurrentUser) => void;
    // Signs out with the backend; rejects if that fails
    onSignOut: () => Promise<void>;
    // The list whose page was opened last, for showing its name as the side menu title on that page
    openList: {id: string, name: string} | null;
    // The light or dark theme, and the top bar's switch for it
    theme: Theme;
    onToggleTheme: () => void;
};

const Menu = ({signedIn, onSignIn, onSignOut, openList, theme, onToggleTheme}: MenuProps) => {
    const navigate = useNavigate();
    const {pathname} = useLocation();
    // On a list's page, its name (once the page has loaded it)
    const listId = matchPath("/lists/:listId", pathname)?.params.listId;
    const listName = openList && openList.id === listId ? openList.name : undefined;
    const title = listName ?? PAGE_TITLES[pathname] ?? "Menu";

    // Which account panel is open (null = hidden); "Sign in" in the side menu toggles it
    const [authView, setAuthView] = useState<"signin" | "signup" | null>(null);

    // Small pop-up message after signing in or out (null = hidden); hides itself after 2 seconds.
    // error = true shows a warning icon instead of the check mark
    const [popup, setPopup] = useState<{message: string, error?: boolean} | null>(null);
    const popupMessage = popup?.message ?? null;
    useEffect(() => {
        if (!popupMessage) return;
        const timer = setTimeout(() => setPopup(null), 2000);
        return () => clearTimeout(timer);
    }, [popupMessage]);

    // The backend said the session ended (App signs you out and GoHomeOnSignOut sends you Home): say why
    useEffect(() => {
        if (!signedIn) return;
        const onSignedOut = () => setPopup({message: "You've been signed out. Please sign in again...", error: true});
        window.addEventListener(SIGNED_OUT_EVENT, onSignedOut);
        return () => window.removeEventListener(SIGNED_OUT_EVENT, onSignedOut);
    }, [signedIn]);

    // Sign-in/sign-up succeeded: close the panel, unlock the rest of the menu, and say so
    function signIn(user: CurrentUser) {
        onSignIn(user);
        setAuthView(null);
        setPopup({message: "Signed in!"});
    }

    // Sign out and say so (GoHomeOnSignOut sends you Home)
    async function signOut() {
        try {
            await onSignOut();
        } catch {
            setPopup({message: "Couldn't sign out. Please try again...", error: true});
            return;
        }
        setPopup({message: "Signed out!"});
    }

    return (
        <>
            {/* Top bar: hamburger button opens the side menu; the light/dark switch sits on the right */}
            <nav className="navbar menu fixed-top px-2">
                <button
                    className="navbar-toggler border-0 shadow-none"
                    type="button"
                    data-bs-toggle="offcanvas"
                    data-bs-target="#sideMenu"
                    aria-controls="sideMenu"
                    aria-label="Open menu"
                >
                    <i className="bi bi-list"/>
                </button>
                {/* App title links back to the recipe list */}
                <Link to="/" className="navbar-brand me-auto ms-2">Recipe Shopper</Link>
                <ThemeToggle theme={theme} onToggle={onToggleTheme}/>
            </nav>

            {/* Side menu: slides in from the left */}
            <div className="offcanvas offcanvas-start side-menu" tabIndex={-1} id="sideMenu" aria-labelledby="sideMenuLabel">
                {/* Header with title and close button */}
                <div className="offcanvas-header">
                    {/* Long titles end in "..."; hover shows the full name */}
                    <h5 className="offcanvas-title text-truncate" id="sideMenuLabel" title={title}>{title}</h5>
                    <button type="button" className="btn-close btn-close-white flex-shrink-0" data-bs-dismiss="offcanvas" aria-label="Close"/>
                </div>
                {/* Menu links: signed out shows only Discover Recipes, Discover Lists and Sign In */}
                <div className="offcanvas-body">
                    <ul className="navbar-nav">
                        <MenuItem icon="bi bi-house-fill" label="Discover Recipes" onClick={() => navigate("/")}/>
                        <MenuItem icon="bi bi-compass-fill" label="Discover Lists" onClick={() => navigate("/discover-lists")}/>
                        {signedIn ? (
                            <>
                                <MenuItem icon="bi bi-list-task" label="My Lists" onClick={() => navigate("/lists")}/>
                                <MenuItem icon="bi bi-journal-text" label="My Recipes" onClick={() => navigate("/my-recipes")}/>
                                <MenuItem icon="bi bi-plus-circle-fill" label="New Recipe" onClick={() => navigate("/new-recipe")}/>
                                <MenuItem icon="bi bi-person-fill" label="My Account" onClick={() => navigate("/account")}/>
                                <MenuItem icon="bi bi-door-closed-fill" label="Sign Out" onClick={signOut}/>
                            </>
                        ) : (
                            <MenuItem icon="bi bi-door-open-fill" label="Sign In" onClick={() => setAuthView(authView ? null : "signin")}/>
                        )}
                    </ul>
                </div>
            </div>

            {authView === "signin" && <Signin onSwitchToSignup={() => setAuthView("signup")} onSignedIn={signIn} onClose={() => setAuthView(null)}/>}
            {/* Sign up has no "Keep me signed in" box, so a new account stays signed in until the browser closes */}
            {authView === "signup" && <Signup onSwitchToSignin={() => setAuthView("signin")} onSignedIn={signIn} onClose={() => setAuthView(null)}/>}

            {/* key restarts the fade-in when the message changes */}
            {popupMessage && (
                <div key={popupMessage} className="success-popup" role="status">
                    <i className={`bi ${popup?.error ? "bi-exclamation-circle-fill" : "bi-check-circle-fill"} me-2`}/>{popupMessage}
                </div>
            )}
        </>
    )
}
export default Menu;
