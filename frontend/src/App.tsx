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
import {sampleLists} from "./data/sampleLists";
import {sampleUser} from "./data/sampleUser";
import type {Recipe} from "./components/Recipe.ts";
import type {RecipeCollection} from "./components/RecipeCollection.ts";
import {getCurrentUser, signOut as apiSignOut, type CurrentUser} from "./api/auth.ts";
import {fetchMyRecipes, fetchRecipes} from "./api/recipes.ts";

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

  // New Recipe doesn't save to the backend yet (the next step), so its recipes don't show on Home or My Recipes
  function addRecipe(recipe: Recipe) {
    console.log("New recipe (not saved yet):", recipe.name);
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

  // Other users' lists the signed-in user saved (stand-in until the backend is ready; changes are gone after a reload)
  const [savedListIds, setSavedListIds] = useState<string[]>(sampleUser.savedListIds);

  // Save someone else's list to My Lists, or remove it again
  function toggleSaved(listId: string) {
    setSavedListIds(current => current.includes(listId) ? current.filter(id => id !== listId) : [...current, listId]);
  }

  // My Lists: the signed-in user's own lists. Discover Lists: every public list, from anyone.
  // (My Lists also shows other users' lists you saved, as long as they're still public)
  const myLists = lists.filter(list => list.userId === sampleUser.id
      || (savedListIds.includes(list.id) && !list.private));
  const publicLists = lists.filter(list => !list.private);
  // Lists whose own page you can open: public ones, plus your own private ones when signed in
  const openableLists = signedIn ? lists.filter(list => !list.private || list.userId === sampleUser.id) : publicLists;

  // Signed in, lists get Private/Public buttons (your own) or Save/Remove buttons (other people's), both on the
  // Lists pages and on a list's own page; signed out, none of them
  const listActions = {
    savedListIds,
    onTogglePrivate: signedIn ? togglePrivate : undefined,
    onToggleSaved: signedIn ? toggleSaved : undefined,
  };

  // My Lists and Discover Lists are the same page, only filled with different lists (like the two recipe pages).
  // Signed in, it also has the New List button. The key gives each its own search and page number when switching.
  function listsPage(key: string, pageLists: RecipeCollection[]) {
    return <ListsPage key={key} lists={pageLists} {...listActions} onAddList={signedIn ? addList : undefined}/>;
  }

  // Show nothing until the backend says who is signed in (normally a moment)
  if (checkingSignIn) return null;

  return (
    <BrowserRouter>
        <Menu signedIn={signedIn} onSignIn={setUser} onSignOut={signOut} lists={openableLists}/>
        <Routes>
            <Route path = "/">
                {/* Home: every recipe, 18 at a time from the backend. My Recipes (below) is the same page, filled
                    from the user's My Recipes instead; the keys give each its own search, sort and page number */}
                <Route index element={<BackendRecipePage key="discover-recipes" load={fetchRecipes} emptyMessage="No recipes here yet." user={user}/>}/>
                {/* Pages below need a signed-in user, unless noted; signed out sends you to Home */}
                <Route path="account" element={<RequireSignIn signedIn={signedIn}>{user && <Account user={user} onUserChange={setUser}/>}</RequireSignIn>}/>
                <Route path="lists" element={<RequireSignIn signedIn={signedIn}>{listsPage("my-lists", myLists)}</RequireSignIn>}/>
                <Route path="my-recipes" element={<RequireSignIn signedIn={signedIn}><BackendRecipePage key="my-recipes" load={fetchMyRecipes} emptyMessage="No recipes in My Recipes yet." user={user}/></RequireSignIn>}/>
                {/* Discover Lists only shows public lists, so it's open to everyone, like Discover Recipes */}
                <Route path="discover-lists" element={listsPage("discover-lists", publicLists)}/>
                {/* A list's own page: public lists are open to everyone; private ones say "List not found." when signed out */}
                <Route path="lists/:listId" element={<ListPage lists={openableLists} {...listActions}/>}/>
                {/* A recipe's own page (View Recipe): open to everyone; private ones only to their owner */}
                <Route path="recipes/:recipeId" element={<RecipeView/>}/>
                <Route path="new-recipe" element={<RequireSignIn signedIn={signedIn}><NewRecipe onSave={addRecipe}/></RequireSignIn>}/>
                {/* Unknown addresses go Home too */}
                <Route path="*" element={<Navigate to="/" replace/>}/>
            </Route>
        </Routes>
    </BrowserRouter>
  )
}

export default App
