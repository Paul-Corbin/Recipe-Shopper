import type {Recipe} from '../components/Recipe.ts'

// Word lists used to build pretend recipe names
const styles = ["Garlic", "Lemon", "Spicy", "Honey", "Smoky", "Herb", "Creamy", "Teriyaki", "Cajun", "Pesto"];
const proteins = ["Chicken", "Beef", "Shrimp", "Tofu", "Salmon", "Pork", "Turkey", "Chickpea", "Mushroom", "Lentil"];
const dishes = ["Pasta", "Tacos", "Stir Fry", "Bowl", "Soup", "Salad", "Skillet", "Curry", "Wraps", "Casserole"];

// 100 dummy recipes: every style + protein pair, with a rotating dish and times
export const sampleRecipes: Recipe[] = Array.from({length: 100}, (_, i) => {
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
