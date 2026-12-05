import {useEffect, useState} from "react";
import {Link, matchPath, useLocation, useNavigate} from "react-router-dom";
import {Signin} from "./Signin.tsx";
import {Signup} from "./Signup.tsx";
import type {RecipeCollection} from "./RecipeCollection.ts";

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
    // keepSignedIn = "Keep me signed in" was ticked
    onSignIn: (keepSignedIn: boolean) => void;
    onSignOut: () => void;
    // All recipe lists, for showing a list's name as the side menu title
    lists: RecipeCollection[];
};

const Menu = ({signedIn, onSignIn, onSignOut, lists}: MenuProps) => {
    const navigate = useNavigate();
    const {pathname} = useLocation();
    // On a list's page, look up its name
    const listId = matchPath("/lists/:listId", pathname)?.params.listId;
    const listName = lists.find(list => list.id === listId)?.name;
    const title = listName ?? PAGE_TITLES[pathname] ?? "Menu";

    // Which account panel is open (null = hidden); "Sign in" in the side menu toggles it
    const [authView, setAuthView] = useState<"signin" | "signup" | null>(null);

    // Small pop-up message after signing in or out (null = hidden); hides itself after 2 seconds
    const [popupMessage, setPopupMessage] = useState<string | null>(null);
    useEffect(() => {
        if (!popupMessage) return;
        const timer = setTimeout(() => setPopupMessage(null), 2000);
        return () => clearTimeout(timer);
    }, [popupMessage]);

    // Sign-in/sign-up succeeded: close the panel, unlock the rest of the menu, and say so
    function signIn(keepSignedIn: boolean) {
        onSignIn(keepSignedIn);
        setAuthView(null);
        setPopupMessage("Signed in!");
    }

    // Sign out and go Home, since Account and Lists need a signed-in user, and say so
    function signOut() {
        onSignOut();
        navigate("/");
        setPopupMessage("Signed out!");
    }

    return (
        <>
            {/* Top bar: hamburger button opens the side menu */}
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
            {/* Sign up has no "Keep me signed in" box, so a new account isn't remembered across reloads */}
            {authView === "signup" && <Signup onSwitchToSignin={() => setAuthView("signin")} onSignedIn={() => signIn(false)} onClose={() => setAuthView(null)}/>}

            {/* key restarts the fade-in when the message changes */}
            {popupMessage && (
                <div key={popupMessage} className="success-popup" role="status">
                    <i className="bi bi-check-circle-fill me-2"/>{popupMessage}
                </div>
            )}
        </>
    )
}
export default Menu;
