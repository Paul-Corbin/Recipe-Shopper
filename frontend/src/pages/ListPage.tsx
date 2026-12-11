import {useEffect, useMemo, useState} from 'react'
import {Link, useNavigate, useParams} from 'react-router-dom'
import BackendRecipePage from './BackendRecipePage.tsx'
import ListActionButton from '../components/ListActionButton.tsx'
import ConfirmDialog from '../components/ConfirmDialog.tsx'
import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {listButtonProps} from '../components/listButtonProps.ts'
import type {CurrentUser} from '../api/auth.ts'
import {deleteList, fetchList, listRecipesLoader, setListPrivate, setListSaved} from '../api/lists.ts'

type ListPageProps = {
    // The signed-in user (null = signed out): signed in, the list gets its Private/Public or Save/Remove button
    user: CurrentUser | null;
    // Tells the side menu the list's name, for its title
    onListLoaded: (list: {id: string, name: string}) => void;
};

// What the backend answered for this list id
type Result =
    | {id: string, list: RecipeCollection}
    | {id: string, error: string};

// One recipe list's full page (opened by "See More"); the same page as Home, filled with the list's recipes,
// plus the list's Private/Public or Save/Remove button in the top left corner (signed in).
// Private lists say "List not found." to everyone but their owner.
const ListPage = ({user, onListLoaded}: ListPageProps) => {
    const {listId = ""} = useParams();
    const navigate = useNavigate();
    // True while asking to confirm Delete
    const [confirmingDelete, setConfirmingDelete] = useState(false);
    const [result, setResult] = useState<Result | null>(null);
    // Bumped after the button's change, to load the list's details again
    const [attempt, setAttempt] = useState(0);
    const [actionError, setActionError] = useState("");
    // The same loader for as long as this list is open (a new one would reload the recipes)
    const load = useMemo(() => listRecipesLoader(listId), [listId]);

    useEffect(() => {
        let current = true;
        fetchList(listId)
            .then(list => {
                if (!current) return;
                setResult({id: listId, list});
                onListLoaded({id: list.id, name: list.name});
            })
            .catch(err => {
                if (current) setResult({id: listId, error: err instanceof Error ? err.message : "Couldn't load this list..."});
            });
        return () => { current = false; };
    }, [listId, attempt, onListLoaded]);

    // Still loading this list (an answer for another list doesn't count)
    if (!result || result.id !== listId) {
        return <main className="container-fluid py-3"><p className="text-center text-body-secondary">Loading list...</p></main>;
    }
    if ("error" in result) {
        return (
            <main className="container-fluid py-3 text-center">
                <p className="text-body-secondary">{result.error === "That list doesn't exist..." ? "List not found." : result.error}</p>
                <Link to="/discover-lists" className="link-app">Back to Discover Lists</Link>
            </main>
        );
    }

    const {list} = result;
    // Runs the button's change with the backend, then loads the list's details again
    async function change(action: () => Promise<unknown>) {
        setActionError("");
        try {
            await action();
            setAttempt(a => a + 1);
        } catch (err) {
            setActionError(err instanceof Error ? err.message : "Couldn't save that. Please try again...");
        }
    }
    const buttonProps = listButtonProps(list, user ? {
        userId: String(user.id),
        onTogglePrivate: () => change(() => setListPrivate(list.id, !list.private)),
        onToggleSaved: () => change(() => setListSaved(list.id, !list.isSaved)),
        onDelete: () => { setActionError(""); setConfirmingDelete(true); },
    } : {});

    // Delete confirmed: the list is gone, so go to My Lists (replacing this page in the history).
    // If it fails, the dialog shows why and stays open.
    async function confirmDelete() {
        await deleteList(list.id);
        navigate("/lists", {replace: true});
    }
    // Signed out there's no button, so nothing goes in the corner
    const hasButton = Boolean(buttonProps.onTogglePrivate || buttonProps.onToggleSaved);

    return (
        <>
            {actionError && <p className="text-center text-danger mt-3 mb-0" role="alert">{actionError}</p>}
            {/* key starts each list on its own page 1, search and sort */}
            <BackendRecipePage key={list.id} load={load} emptyMessage="No recipes in this list yet." user={user}
                               cornerButton={hasButton ? <ListActionButton {...buttonProps}/> : undefined}/>
            {confirmingDelete && (
                <ConfirmDialog title="Delete List?" confirmLabel="Delete List" busyLabel="Deleting..."
                               onConfirm={confirmDelete} onCancel={() => setConfirmingDelete(false)}>
                    <p className="mb-2"><strong className="text-break">"{list.name}"</strong> will be deleted for good,
                        including from the My Lists of anyone who saved it.</p>
                    <p className="mb-0 small text-body-secondary">The recipes in it won't be deleted. This can't be undone.</p>
                </ConfirmDialog>
            )}
        </>
    )
}
export default ListPage;
