// Dummy owner of the sample recipes and lists (stand-in until recipes and lists come from the backend).
// Signing in now goes through the backend; until lists and recipes do too, the signed-in user
// sees this sample user's My Lists and My Recipes.
export const sampleUser = {
    id: "user-1",
    username: "paul",
    email: "paul@example.com",
    // Other users' public lists this user saved; they show on My Lists with a Remove button instead of Public/Private
    savedListIds: ["16", "17", "21"],
};
