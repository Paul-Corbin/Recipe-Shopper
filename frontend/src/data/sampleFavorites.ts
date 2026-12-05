import type {Recipe} from '../components/Recipe.ts'
import {sampleRecipes} from './sampleRecipes.ts'

// 10 dummy favorites: every other sample recipe (stand-in for API call)
export const sampleFavorites: Recipe[] = sampleRecipes.filter((_, i) => i % 2 === 0).slice(0, 10);
