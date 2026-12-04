import RecipeList from '../components/RecipeList.tsx'
import type {Recipe} from '../components/Recipe.ts'
const Home = () => {
    //Stand-in for API call
    const recipes: Recipe[] = [
        {
            id: "1",
            name: "Chicken Alfredo",
            description: "Creamy alfredo sauce, Fettuccine pasta, and grilled chicken.",
            img: "https://cdn.apartmenttherapy.info/image/upload/f_jpg,q_auto:eco,c_fill,g_auto,w_1500,ar_4:3/k%2FPhoto%2FRecipes%2F2023-06-chicken-alfredo-pasta-reshoot%2Fchicken-alfredo-pasta-1-horizontal_e45173-crop",
            footer: "Prep time: 30 mins.\nCook time: 30 mins."
        },
        {
            id: "1",
            name: "Chicken Alfredo",
            description: "Creamy alfredo sauce, Fettuccine pasta, and grilled chicken.",
            img: "https://cdn.apartmenttherapy.info/image/upload/f_jpg,q_auto:eco,c_fill,g_auto,w_1500,ar_4:3/k%2FPhoto%2FRecipes%2F2023-06-chicken-alfredo-pasta-reshoot%2Fchicken-alfredo-pasta-1-horizontal_e45173-crop",
            footer: "Prep time: 30 mins.\nCook time: 30 mins."
        }
    ]
    return (
        // Full-width Bootstrap container with vertical padding
        <main className="container-fluid py-3">
            <RecipeList recipes={recipes} />
        </main>
    )
}
export default Home;