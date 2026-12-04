import {useState} from "react";
import {Signin} from "./Signin.tsx";

type MenuItemProps = {
    icon: string;
    label: string;
    onClick: () => void;
};

// A single entry in the side menu. data-bs-dismiss closes the offcanvas after a click.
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

const Menu = () => {
    const [showSignin, setShowSignin] = useState(true);

    return (
        <>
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
                <span className="navbar-brand me-auto ms-2">Recipe Shopper</span>
            </nav>

            <div className="offcanvas offcanvas-start side-menu" tabIndex={-1} id="sideMenu" aria-labelledby="sideMenuLabel">
                <div className="offcanvas-header">
                    <h5 className="offcanvas-title" id="sideMenuLabel">Menu</h5>
                    <button type="button" className="btn-close btn-close-white" data-bs-dismiss="offcanvas" aria-label="Close"/>
                </div>
                <div className="offcanvas-body">
                    <ul className="navbar-nav">
                        <MenuItem icon="bi bi-person-fill" label="Account" onClick={() => console.log("Account clicked")}/>
                        <MenuItem icon="bi bi-star-fill" label="Favorites" onClick={() => console.log("Favorites clicked")}/>
                        <MenuItem icon="bi bi-list-task" label="Lists" onClick={() => console.log("Lists clicked")}/>
                        <MenuItem icon="bi bi-door-open-fill" label="Sign in" onClick={() => setShowSignin(!showSignin)}/>
                    </ul>
                </div>
            </div>

            {showSignin && <Signin/>}
        </>
    )
}
export default Menu;
