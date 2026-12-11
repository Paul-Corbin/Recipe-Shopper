type ListActionButtonProps = {
    // The list's name, for screen readers
    title: string;
    // Your own list: give these for the Private/Public button
    isPrivate?: boolean;
    onTogglePrivate?: () => void;
    // Your own list: give this for a Delete button beside Private/Public (the page asks before deleting)
    onDelete?: () => void;
    // Someone else's list: give these for the Save/Remove button instead
    isSaved?: boolean;
    onToggleSaved?: () => void;
};

// Small button beside a list's title (Lists pages) or in the top right of its own page:
// Private/Public (and Delete, when given) for your own lists, Save/Remove for other people's, nothing when signed out
const ListActionButton = ({title, isPrivate = false, onTogglePrivate, onDelete, isSaved = false, onToggleSaved}: ListActionButtonProps) => {
    // Shows the list's current setting; click to switch it
    if (onTogglePrivate) {
        const privacyButton = (
            <button type="button" className={`btn btn-sm privacy-button flex-shrink-0${isPrivate ? "" : " is-public"}`}
                    onClick={onTogglePrivate}
                    aria-label={`${title} is ${isPrivate ? "private" : "public"}; click to make it ${isPrivate ? "public" : "private"}`}>
                <i className={`bi ${isPrivate ? "bi-lock-fill" : "bi-globe2"} me-1`}/>{isPrivate ? "Private" : "Public"}
            </button>
        );
        if (!onDelete) return privacyButton;
        return (
            <div className="d-flex gap-2 flex-shrink-0">
                {privacyButton}
                <button type="button" className="btn btn-sm delete-list-button flex-shrink-0" onClick={onDelete}
                        aria-label={`Delete ${title}`} title="Delete list">
                    <i className="bi bi-trash3"/>
                </button>
            </div>
        )
    }
    // Save adds the list to My Lists; Remove takes it off again
    if (onToggleSaved) {
        return (
            <button type="button" className={`btn btn-sm privacy-button flex-shrink-0${isSaved ? "" : " is-public"}`}
                    onClick={onToggleSaved}
                    aria-label={isSaved ? `Remove ${title} from My Lists` : `Save ${title} to My Lists`}>
                <i className={`bi ${isSaved ? "bi-bookmark-dash" : "bi-bookmark-plus-fill"} me-1`}/>{isSaved ? "Remove" : "Save"}
            </button>
        )
    }
    return null;
}
export default ListActionButton;
