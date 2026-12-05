type PagerProps = {
    page: number;
    pageCount: number;
    onChange: (page: number) => void;
};

// Bootstrap page buttons: Prev, numbered pages, Next
const Pager = ({page, pageCount, onChange}: PagerProps) => {
    // Hide when everything fits on one page
    if (pageCount <= 1) return null;

    // Builds one page button; disabled/active control its look, step marks Prev/Next
    const item = (label: string, target: number, disabled = false, active = false, step = false) => (
        <li key={label} className={`page-item${disabled ? " disabled" : ""}${active ? " active" : ""}${step ? " step" : ""}`}>
            <button type="button" className="page-link" onClick={() => onChange(target)} disabled={disabled}>
                {label}
            </button>
        </li>
    );

    return (
        <nav aria-label="Recipe pages" className="pager mt-4">
            <ul className="pagination justify-content-center flex-wrap">
                {item("Prev", page - 1, page === 1, false, true)}
                {Array.from({length: pageCount}, (_, i) => item(String(i + 1), i + 1, false, i + 1 === page))}
                {item("Next", page + 1, page === pageCount, false, true)}
            </ul>
        </nav>
    );
}
export default Pager;
