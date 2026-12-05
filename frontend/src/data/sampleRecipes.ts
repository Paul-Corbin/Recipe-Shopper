import type {Recipe} from '../components/Recipe.ts'

// Word lists used to build pretend recipe names
const styles = ["Garlic", "Lemon", "Spicy", "Honey", "Smoky", "Herb", "Creamy", "Teriyaki", "Cajun", "Pesto"];
const proteins = ["Chicken", "Beef", "Shrimp", "Tofu", "Salmon", "Pork", "Turkey", "Chickpea", "Mushroom", "Lentil"];
const dishes = ["Pasta", "Tacos", "Stir Fry", "Bowl", "Soup", "Salad", "Skillet", "Curry", "Wraps", "Casserole"];

// 3 dummy recipes with very long names, for checking that long titles get cut off
export const longNameRecipes: Recipe[] = [
    {
        id: "101",
        name: "Slow-Roasted Garlic and Rosemary Chicken Thighs with Crispy Smashed Potatoes and Lemon Herb Gravy",
        description: "A long-named test recipe: roasted chicken thighs with smashed potatoes and gravy.",
        img: "",
        footer: "Prep time: 20 mins.\nCook time: 60 mins.",
    },
    {
        id: "102",
        name: "Grandma's Famous Triple-Layer Chocolate Fudge Brownie Cheesecake with Salted Caramel Drizzle",
        description: "A long-named test recipe: brownie cheesecake with salted caramel.",
        img: "",
        footer: "Prep time: 30 mins.\nCook time: 75 mins.",
    },
    {
        id: "103",
        name: "Extra Spicy Sriracha Honey Glazed Salmon Rice Bowls with Pickled Cucumbers, Avocado, and Sesame",
        description: "A long-named test recipe: glazed salmon rice bowls with pickles and avocado.",
        img: "",
        footer: "Prep time: 15 mins.\nCook time: 20 mins.",
    },
];

// 100 dummy recipes: every style + protein pair, with a rotating dish and times
const generatedRecipes: Recipe[] = Array.from({length: 100}, (_, i) => {
    const style = styles[i % 10];
    const protein = proteins[Math.floor(i / 10)];
    const dish = dishes[(i * 3) % 10];
    return {
        id: String(i + 1),
        name: `${style} ${protein} ${dish}`,
        description: `A quick ${style.toLowerCase()} ${dish.toLowerCase()} made with ${protein.toLowerCase()}.`,
        img: "",
        footer: `Prep time: ${10 + (i % 4) * 5} mins.\nCook time: ${15 + (i % 6) * 5} mins.`,
    };
});

// All sample recipes; the long-named ones come first so they show on Home's first page
export const sampleRecipes: Recipe[] = [...longNameRecipes, ...generatedRecipes];
