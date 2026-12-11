import {useEffect, useState} from 'react'
import {BrowserRouter, Navigate, Routes, Route} from 'react-router-dom';
import Menu from "./components/Menu.tsx"
import RequireSignIn from "./components/RequireSignIn.tsx"
import BackendRecipePage from "./pages/BackendRecipePage";
import RecipeView from "./pages/RecipeView";
import Account from "./pages/Account";
import ListsPage from "./pages/ListsPage";
import ListPage from "./pages/ListPage";
import NewRecipe from "./pages/NewRecipe";
import {getCurrentUser, signOut as apiSignOut, type CurrentUser} from "./api/auth.ts";
import {fetchMyRecipes, fetchRecipes} from "./api/recipes.ts";
import {fetchMyLists, fetchPublicLists} from "./api/lists.ts";

function App() {
  // The signed-in user (null = signed out), shared by the side menu and the page guards.
  // The backend remembers sign-ins with cookies, so on load ask it who is signed in.
  const [user, setUser] = useState<CurrentUser | null>(null);
  // True until that first answer arrives, so pages that need a signed-in user don't send you Home on a reload
  const [checkingSignIn, setCheckingSignIn] = useState(true);
  const signedIn = user !== null;

  useEffect(() => {
    getCurrentUser()
        .then(setUser)
        // Backend unreachable: carry on signed out
        .catch(() => setUser(null))
        .finally(() => setCheckingSignIn(false));
  }, []);

  async function signOut() {
    await apiSignOut();
    setUser(null);
  }

  // The list whose page was opened last, so the side menu can show its name as the title on that page
  const [openList, setOpenList] = useState<{id: string, name: string} | null>(null);

  // Show nothing until the backend says who is signed in (normally a moment)
  if (checkingSignIn) return null;

  return (
    <BrowserRouter>
        <Menu signedIn={signedIn} onSignIn={setUser} onSignOut={signOut} openList={openList}/>
        <Routes>
            <Route path = "/">
                {/* Home: every recipe, 18 at a time from the backend. My Recipes (below) is the same page, filled
                    from the user's My Recipes instead; the keys give each its own search, sort and page number */}
                <Route index element={<BackendRecipePage key="discover-recipes" load={fetchRecipes} emptyMessage="No recipes here yet." user={user}/>}/>
                {/* Pages below need a signed-in user, unless noted; signed out sends you to Home */}
                <Route path="account" element={<RequireSignIn signedIn={signedIn}>{user && <Account user={user} onUserChange={setUser}/>}</RequireSignIn>}/>
                {/* My Lists and Discover Lists are the same page, filled from the backend with different lists
                    (like the two recipe pages); the keys give each its own search and page number */}
                <Route path="lists" element={<RequireSignIn signedIn={signedIn}><ListsPage key="my-lists" load={fetchMyLists} user={user}/></RequireSignIn>}/>
                <Route path="my-recipes" element={<RequireSignIn signedIn={signedIn}><BackendRecipePage key="my-recipes" load={fetchMyRecipes} emptyMessage="No recipes in My Recipes yet." user={user}/></RequireSignIn>}/>
                {/* Discover Lists only shows public lists, so it's open to everyone, like Discover Recipes */}
                <Route path="discover-lists" element={<ListsPage key="discover-lists" load={fetchPublicLists} user={user}/>}/>
                {/* A list's own page: public lists are open to everyone; private ones say "List not found." when signed out */}
                <Route path="lists/:listId" element={<ListPage user={user} onListLoaded={setOpenList}/>}/>
                {/* A recipe's own page (View Recipe): open to everyone; private ones only to their owner */}
                <Route path="recipes/:recipeId" element={<RecipeView/>}/>
                <Route path="new-recipe" element={<RequireSignIn signedIn={signedIn}><NewRecipe/></RequireSignIn>}/>
                {/* Unknown addresses go Home too */}
                <Route path="*" element={<Navigate to="/" replace/>}/>
            </Route>
        </Routes>
    </BrowserRouter>
  )
}

export default App
