import {apiRequest} from './client.ts'
import type {CurrentUser} from './auth.ts'
import type {Theme} from '../theme.ts'

// Changes the signed-in user's username, email and/or theme (a field left out stays as it is); returns the updated user
export function updateAccount(changes: {username?: string, email?: string, theme?: Theme}): Promise<CurrentUser> {
    return apiRequest<CurrentUser>("/account", {method: "PATCH", body: changes});
}

// Changes the signed-in user's password; the backend checks the current one first
export function changePassword(currentPassword: string, newPassword: string): Promise<void> {
    return apiRequest<void>("/account/password", {method: "POST", body: {currentPassword, newPassword}});
}
