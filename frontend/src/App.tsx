import {useState} from 'react'
import {BrowserRouter, Routes, Route} from 'react-router-dom';
import Menu from "./components/Menu.tsx"
import RecipePage from "./pages/RecipePage";
import Account from "./pages/Account";
import Lists from "./pages/Lists";
import ListPage from "./pages/ListPage";
import NewRecipe from "./pages/NewRecipe";
import {sampleRecipes} from "./data/sampleRecipes";
import type {Recipe} from "./components/Recipe.ts";

function App() {
  // All recipes on Home: the samples plus any saved on the New Recipe page
  // (stand-in until the backend is ready; saved recipes are gone after a page reload)
  const [recipes, setRecipes] = useState<Recipe[]>(sampleRecipes);

  // New recipes go first so they show at the top of Home
  function addRecipe(recipe: Recipe) {
    setRecipes(current => [recipe, ...current]);
  }

  return (
    <BrowserRouter>
        <Menu/>
        <Routes>
            <Route path = "/">
                {/* Home: the recipe page filled with sample data plus saved recipes (stand-in for API call) */}
                <Route index element={<RecipePage recipes={recipes}/>}/>
                <Route path="account" element={<Account/>}/>
                <Route path="lists" element={<Lists/>}/>
                <Route path="lists/:listId" element={<ListPage/>}/>
                <Route path="new-recipe" element={<NewRecipe onSave={addRecipe}/>}/>
            </Route>
        </Routes>
    </BrowserRouter>
  )
}

export default App
