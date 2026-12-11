import {apiRequest} from './client.ts'
import type {CurrentUser} from './auth.ts'

// Changes the signed-in user's username and/or email (a field left out stays as it is); returns the updated user
export function updateAccount(changes: {username?: string, email?: string}): Promise<CurrentUser> {
    return apiRequest<CurrentUser>("/account", {method: "PATCH", body: changes});
}
