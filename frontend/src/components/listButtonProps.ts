import type {RecipeCollection} from './RecipeCollection.ts'
import {sampleUser} from '../data/sampleUser.ts'

// What a page knows about the signed-in user's lists; the handlers are left out when signed out
export type ListActions = {
    // Other users' lists the signed-in user saved
    savedListIds?: string[];
    // Flips one of your lists between private and public
    onTogglePrivate?: (listId: string) => void;
    // Saves someone else's list to My Lists, or removes it
    onToggleSaved?: (listId: string) => void;
};

// Props for a list's ListActionButton: the list's owner gets Private/Public, everyone else Save/Remove
export function listButtonProps(list: RecipeCollection, {savedListIds = [], onTogglePrivate, onToggleSaved}: ListActions) {
    const isOwn = list.userId === sampleUser.id;
    return {
        title: list.name,
        isPrivate: list.private,
        onTogglePrivate: onTogglePrivate && isOwn ? () => onTogglePrivate(list.id) : undefined,
        isSaved: savedListIds.includes(list.id),
        onToggleSaved: onToggleSaved && !isOwn ? () => onToggleSaved(list.id) : undefined,
    };
}
