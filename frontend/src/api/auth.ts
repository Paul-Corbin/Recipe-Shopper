import {ApiError, apiRequest} from './client.ts'
import type {Theme} from '../theme.ts'

// The signed-in user (AuthRequests.CurrentUser in the backend)
export interface CurrentUser {
    id: number;
    username: string;
    email: string;
    // Their light or dark theme, saved with the account; null until they first use the switch
    theme: Theme | null;
}

// Who is signed in, or null if nobody is (the session or "Keep me signed in" cookie decides)
export async function getCurrentUser(): Promise<CurrentUser | null> {
    try {
        return await apiRequest<CurrentUser>("/auth/me");
    } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null;
        throw error;
    }
}

// keepSignedIn = "Keep me signed in": also stay signed in after the browser closes (for two weeks)
export function signIn(username: string, password: string, keepSignedIn: boolean): Promise<CurrentUser> {
    return apiRequest<CurrentUser>("/auth/login", {method: "POST", body: {username, password, keepSignedIn}});
}

// Makes the account and signs in
export function signUp(username: string, email: string, password: string): Promise<CurrentUser> {
    return apiRequest<CurrentUser>("/auth/signup", {method: "POST", body: {username, email, password}});
}

export function signOut(): Promise<void> {
    return apiRequest<void>("/auth/logout", {method: "POST"});
}
