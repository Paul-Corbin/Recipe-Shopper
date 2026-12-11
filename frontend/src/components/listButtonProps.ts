import type {RecipeCollection} from './RecipeCollection.ts'

// What a page knows about the signed-in user and their lists; the handlers are left out when signed out
export type ListActions = {
    // The signed-in user's id, to tell their own lists from other people's
    userId?: string;
    // Flips one of your lists between private and public
    onTogglePrivate?: (list: RecipeCollection) => void;
    // Saves someone else's list to My Lists, or removes it
    onToggleSaved?: (list: RecipeCollection) => void;
    // Asks to delete one of your lists
    onDelete?: (list: RecipeCollection) => void;
};

// Props for a list's ListActionButton: the list's owner gets Private/Public, everyone else Save/Remove
export function listButtonProps(list: RecipeCollection, {userId, onTogglePrivate, onToggleSaved, onDelete}: ListActions) {
    const isOwn = list.userId === userId;
    return {
        title: list.name,
        isPrivate: list.private,
        onTogglePrivate: onTogglePrivate && isOwn ? () => onTogglePrivate(list) : undefined,
        onDelete: onDelete && isOwn ? () => onDelete(list) : undefined,
        isSaved: list.isSaved ?? false,
        onToggleSaved: onToggleSaved && !isOwn ? () => onToggleSaved(list) : undefined,
    };
}
