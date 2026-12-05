import type {RecipeCollection} from '../components/RecipeCollection.ts'
import {longNameRecipes, sampleRecipes} from './sampleRecipes.ts'
import {sampleUser} from './sampleUser.ts'

// Names for the 15 pretend lists
const listNames = [
    "Paul's Favorites", "Weeknight Dinners", "Meal Prep", "Date Night", "Quick Lunches",
    "Comfort Food", "Game Day", "Healthy Picks", "Spicy Stuff", "Family Classics",
    "Try Soon", "Holiday Menu", "Budget Meals", "Summer Grilling", "Leftover Ideas",
];

// Seeded random numbers (0-1) so the lists come out the same on every load
function seededRandom(seed: number) {
    return () => {
        seed = (seed + 0x6D2B79F5) | 0;
        let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
        t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
        return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
}
const random = seededRandom(42);

// 15 dummy lists owned by the sample user, each a random pick of 6-20 sample recipes (stand-in for API call);
// Paul's Favorites also starts with the long-named recipes so they show on the Lists page.
// Favorites and every third list start private; the rest start public.
export const sampleLists: RecipeCollection[] = listNames.map((name, i) => {
    const size = 6 + Math.floor(random() * 15);
    const shuffled = [...sampleRecipes].sort(() => random() - 0.5);
    const isFavorites = name === "Paul's Favorites";
    const picked = shuffled.slice(0, size);
    return {
        id: String(i + 1),
        name,
        userId: sampleUser.id,
        private: isFavorites || i % 3 === 0,
        isFavorites,
        // Long-named recipes up front, without repeating any the random pick already has
        recipes: isFavorites
            ? [...longNameRecipes, ...picked.filter(r => !longNameRecipes.includes(r))]
            : picked,
    };
});
