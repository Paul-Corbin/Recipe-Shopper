// import { useState } from 'react'
import {BrowserRouter, Routes, Route} from 'react-router-dom';
import Menu from "./components/Menu.tsx"
import RecipePage from "./pages/RecipePage";
import Account from "./pages/Account";
import Lists from "./pages/Lists";
import ListPage from "./pages/ListPage";
import NewRecipe from "./pages/NewRecipe";
import {sampleRecipes} from "./data/sampleRecipes";

function App() {
  // const [count, setCount] = useState(0)
  return (
    <BrowserRouter>
        <Menu/>
        <Routes>
            <Route path = "/">
                {/* Home: the recipe page filled with sample data (stand-in for API call) */}
                <Route index element={<RecipePage recipes={sampleRecipes}/>}/>
                <Route path="account" element={<Account/>}/>
                <Route path="lists" element={<Lists/>}/>
                <Route path="lists/:listId" element={<ListPage/>}/>
                <Route path="new-recipe" element={<NewRecipe/>}/>
            </Route>
        </Routes>
    </BrowserRouter>
  )
}

export default App
