import {useState} from 'react'
import {BrowserRouter, Navigate, Routes, Route} from 'react-router-dom';
import Menu from "./components/Menu.tsx"
import RequireSignIn from "./components/RequireSignIn.tsx"
import RecipePage from "./pages/RecipePage";
import Account from "./pages/Account";
import Lists from "./pages/Lists";
import ListPage from "./pages/ListPage";
import NewRecipe from "./pages/NewRecipe";
import {sampleRecipes} from "./data/sampleRecipes";
import type {Recipe} from "./components/Recipe.ts";

function App() {
  // Signed-in state, shared by the side menu and the page guards
  // (stand-in until the backend is ready; resets on page reload)
  const [signedIn, setSignedIn] = useState(false);

  // All recipes on Home: the samples plus any saved on the New Recipe page
  // (stand-in until the backend is ready; saved recipes are gone after a page reload)
  const [recipes, setRecipes] = useState<Recipe[]>(sampleRecipes);

  // New recipes go first so they show at the top of Home
  function addRecipe(recipe: Recipe) {
    setRecipes(current => [recipe, ...current]);
  }

  return (
    <BrowserRouter>
        <Menu signedIn={signedIn} setSignedIn={setSignedIn}/>
        <Routes>
            <Route path = "/">
                {/* Home: the recipe page filled with sample data plus saved recipes (stand-in for API call) */}
                <Route index element={<RecipePage recipes={recipes}/>}/>
                {/* Every other page needs a signed-in user; signed out sends you to Home */}
                <Route path="account" element={<RequireSignIn signedIn={signedIn}><Account/></RequireSignIn>}/>
                <Route path="lists" element={<RequireSignIn signedIn={signedIn}><Lists/></RequireSignIn>}/>
                <Route path="lists/:listId" element={<RequireSignIn signedIn={signedIn}><ListPage/></RequireSignIn>}/>
                <Route path="new-recipe" element={<RequireSignIn signedIn={signedIn}><NewRecipe onSave={addRecipe}/></RequireSignIn>}/>
                {/* Unknown addresses go Home too */}
                <Route path="*" element={<Navigate to="/" replace/>}/>
            </Route>
        </Routes>
    </BrowserRouter>
  )
}

export default App
