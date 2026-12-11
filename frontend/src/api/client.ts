// Calls to the backend. In development Vite forwards /api to it (see vite.config.ts).

// The error message the backend sent (ApiError), with the HTTP status; status 0 means the server couldn't be reached
export class ApiError extends Error {
    readonly status: number;

    constructor(status: number, message: string) {
        super(message);
        this.name = "ApiError";
        this.status = status;
    }
}

const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";

// The CSRF token the backend put in a cookie, or null if it hasn't yet
function readCsrfCookie(): string | null {
    const match = document.cookie.match(new RegExp(`(?:^|; )${CSRF_COOKIE}=([^;]*)`));
    return match ? decodeURIComponent(match[1]) : null;
}

// Requests that change something must send the token back in a header; ask for one if there's no cookie yet
async function csrfToken(): Promise<string | null> {
    const token = readCsrfCookie();
    if (token) return token;
    await fetch("/api/auth/csrf", {credentials: "include"});
    return readCsrfCookie();
}

// Sent (on window) when the backend answers 401 to a request that needed a signed-in user: the session
// ended (e.g. it expired), so the app should treat you as signed out. Sign-in and "who am I" don't count.
export const SIGNED_OUT_EVENT = "recipe-shopper:signed-out";
const SIGNED_OUT_MESSAGE = "You've been signed out. Please sign in again...";

type RequestOptions = {
    method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
    // Sent as JSON, or as is when it's FormData (an upload with files)
    body?: unknown;
};

// Sends a request and returns the JSON reply (undefined for an empty one); throws ApiError when it fails
export async function apiRequest<T>(path: string, {method = "GET", body}: RequestOptions = {}): Promise<T> {
    const headers: Record<string, string> = {Accept: "application/json"};
    const isUpload = body instanceof FormData;
    // FormData sets its own Content-Type (with the boundary between parts)
    if (body !== undefined && !isUpload) headers["Content-Type"] = "application/json";
    if (method !== "GET") {
        const token = await csrfToken();
        if (token) headers[CSRF_HEADER] = token;
    }

    let response: Response;
    try {
        response = await fetch(`/api${path}`, {
            method,
            headers,
            body: body === undefined ? undefined : isUpload ? body : JSON.stringify(body),
            credentials: "include",
        });
    } catch {
        throw new ApiError(0, "Couldn't reach the server. Please try again...");
    }

    // Errors from outside the backend (e.g. the dev proxy when the backend is down) may not be JSON
    const text = await response.text();
    let data;
    try {
        data = text ? JSON.parse(text) : undefined;
    } catch {
        data = undefined;
    }
    if (!response.ok) {
        if (response.status === 401 && !path.startsWith("/auth/")) {
            window.dispatchEvent(new Event(SIGNED_OUT_EVENT));
            throw new ApiError(401, SIGNED_OUT_MESSAGE);
        }
        const message = typeof data?.message === "string" ? data.message : "Something went wrong. Please try again...";
        throw new ApiError(response.status, message);
    }
    return data as T;
}
