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
import {sampleLists} from "./data/sampleLists";
import {sampleUser} from "./data/sampleUser";
import type {Recipe} from "./components/Recipe.ts";
import type {RecipeCollection} from "./components/RecipeCollection.ts";

// Session storage key that remembers you're signed in across page reloads ("Keep me signed in")
const SIGNED_IN_KEY = "recipe-shopper-signed-in";

function App() {
  // Signed-in state, shared by the side menu and the page guards (stand-in until the backend is ready).
  // Starts signed in if "Keep me signed in" was ticked earlier in this tab.
  const [signedIn, setSignedIn] = useState(() => sessionStorage.getItem(SIGNED_IN_KEY) === "true");

  // "Keep me signed in" ticked: remember it in this tab's session storage, so a page reload keeps
  // you signed in (closing the tab forgets it). Not ticked: a reload signs you out.
  function signIn(keepSignedIn: boolean) {
    setSignedIn(true);
    if (keepSignedIn) sessionStorage.setItem(SIGNED_IN_KEY, "true");
    else sessionStorage.removeItem(SIGNED_IN_KEY);
  }

  function signOut() {
    setSignedIn(false);
    sessionStorage.removeItem(SIGNED_IN_KEY);
  }

  // All recipes on Home: the samples plus any saved on the New Recipe page
  // (stand-in until the backend is ready; saved recipes are gone after a page reload)
  const [recipes, setRecipes] = useState<Recipe[]>(sampleRecipes);

  // New recipes go first so they show at the top of Home
  function addRecipe(recipe: Recipe) {
    setRecipes(current => [recipe, ...current]);
  }

  // All recipe lists: the samples plus any made with New List (stand-in until the backend is ready;
  // new lists and privacy changes are gone after a page reload)
  const [lists, setLists] = useState<RecipeCollection[]>(sampleLists);

  // New List: an empty list owned by the signed-in user, added first so it shows right under Favorites
  function addList(name: string, isPrivate: boolean) {
    const list: RecipeCollection = {
      id: `new-${Date.now()}`,
      name,
      userId: sampleUser.id,
      private: isPrivate,
      recipes: [],
    };
    setLists(current => [list, ...current]);
  }

  // Flip one list between private and public
  function togglePrivate(listId: string) {
    setLists(current => current.map(list => list.id === listId ? {...list, private: !list.private} : list));
  }

  return (
    <BrowserRouter>
        <Menu signedIn={signedIn} onSignIn={signIn} onSignOut={signOut} lists={lists}/>
        <Routes>
            <Route path = "/">
                {/* Home: the recipe page filled with sample data plus saved recipes (stand-in for API call) */}
                <Route index element={<RecipePage recipes={recipes}/>}/>
                {/* Every other page needs a signed-in user; signed out sends you to Home */}
                <Route path="account" element={<RequireSignIn signedIn={signedIn}><Account/></RequireSignIn>}/>
                <Route path="lists" element={<RequireSignIn signedIn={signedIn}>
                    <Lists lists={lists} onAddList={addList} onTogglePrivate={togglePrivate}/>
                </RequireSignIn>}/>
                <Route path="lists/:listId" element={<RequireSignIn signedIn={signedIn}><ListPage lists={lists}/></RequireSignIn>}/>
                <Route path="new-recipe" element={<RequireSignIn signedIn={signedIn}><NewRecipe onSave={addRecipe}/></RequireSignIn>}/>
                {/* Unknown addresses go Home too */}
                <Route path="*" element={<Navigate to="/" replace/>}/>
            </Route>
        </Routes>
    </BrowserRouter>
  )
}

export default App
