// Dummy user (stand-in for API call). Sign in with username "paul" and password "password123".
// Plain-text password is for this sample only; the real backend will check passwords itself.
export const sampleUser = {
    id: "user-1",
    username: "paul",
    email: "paul@example.com",
    password: "password123",
    // Other users' public lists this user saved; they show on My Lists with a Remove button instead of Public/Private
    savedListIds: ["16", "17", "21"],
};
