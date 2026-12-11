import {useEffect, useState, type ReactNode} from 'react'
import '../styles/signin.css'

type ConfirmDialogProps = {
    title: string;
    // What will happen, shown under the title
    children: ReactNode;
    // The red button's text, e.g. "Delete List"
    confirmLabel: string;
    // Shown on the red button while onConfirm runs, e.g. "Deleting..."
    busyLabel: string;
    // Does the change; if it rejects, its message shows and the dialog stays open
    onConfirm: () => Promise<void>;
    onCancel: () => void;
};

// Pop-up that asks before something that can't be undone, over a dimmed page (the same panel as New List).
// Cancel is focused first, so pressing Enter by accident doesn't confirm; Escape or the X also cancel.
const ConfirmDialog = ({title, children, confirmLabel, busyLabel, onConfirm, onCancel}: ConfirmDialogProps) => {
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");

    useEffect(() => {
        function onKeyDown(e: KeyboardEvent) {
            if (e.key === "Escape" && !busy) onCancel();
        }
        document.addEventListener("keydown", onKeyDown);
        return () => document.removeEventListener("keydown", onKeyDown);
    }, [busy, onCancel]);

    async function confirm() {
        setBusy(true);
        setError("");
        try {
            await onConfirm();
        } catch (err) {
            setError(err instanceof Error ? err.message : "Couldn't do that. Please try again...");
            setBusy(false);
        }
    }

    return (
        <div className="signin" onClick={e => { if (e.target === e.currentTarget && !busy) onCancel(); }}>
            <div className="wrapper" role="alertdialog" aria-modal="true" aria-labelledby="confirm-title"
                 aria-describedby="confirm-text">
                <button type="button" className="btn-close close-button" aria-label="Close" disabled={busy} onClick={onCancel}/>
                <h2 id="confirm-title" className="fw-bold text-center mb-3">{title}</h2>
                <div id="confirm-text" className="mb-4">{children}</div>

                {error && <p className="text-danger small mb-3" role="alert">{error}</p>}

                <div className="d-flex flex-column gap-2">
                    <button type="button" className="btn btn-danger fw-bold w-100" disabled={busy} onClick={confirm}>
                        <i className="bi bi-trash3 me-2"/>{busy ? busyLabel : confirmLabel}
                    </button>
                    <button type="button" className="btn btn-outline-secondary w-100" disabled={busy} autoFocus onClick={onCancel}>
                        Cancel
                    </button>
                </div>
            </div>
        </div>
    )
}
export default ConfirmDialog;
