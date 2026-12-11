// Light or dark theme for the whole app. The choice is kept in the browser (localStorage) and shown on the
// page root as data-theme (the app's colors, styles/theme.css) and data-bs-theme (Bootstrap's own dark mode
// for text boxes, checkboxes and close buttons). index.html sets it before the page first draws.
export type Theme = "light" | "dark";

const STORAGE_KEY = "recipe-shopper-theme";

// The theme on the page right now
export function currentTheme(): Theme {
    return document.documentElement.dataset.theme === "light" ? "light" : "dark";
}

// Switch the whole app to a theme and remember it for next time
export function setTheme(theme: Theme) {
    const root = document.documentElement;
    root.dataset.theme = theme;
    root.dataset.bsTheme = theme;
    try {
        localStorage.setItem(STORAGE_KEY, theme);
    } catch {
        // Storage blocked (e.g. private browsing): the theme still applies until the page closes
    }
}
