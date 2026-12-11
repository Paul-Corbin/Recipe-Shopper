import type {Theme} from '../theme.ts'

type ThemeToggleProps = {
    // The theme on the page now
    theme: Theme;
    // Switches to the other theme (App saves it to the browser, and to the account when signed in)
    onToggle: () => void;
};

// Light/dark switch at the right of the top bar: a sun on the dark theme (click for light),
// a moon on the light theme (click for dark)
const ThemeToggle = ({theme, onToggle}: ThemeToggleProps) => {
    const next: Theme = theme === "dark" ? "light" : "dark";
    return (
        <button type="button" className="btn theme-toggle" onClick={onToggle}
                aria-label={`Switch to ${next} theme`} title={`Switch to ${next} theme`}>
            <i className={`bi ${theme === "dark" ? "bi-sun-fill" : "bi-moon-stars-fill"}`}/>
        </button>
    )
}
export default ThemeToggle;
