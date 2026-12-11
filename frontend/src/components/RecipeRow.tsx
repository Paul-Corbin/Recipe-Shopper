import {useEffect, useRef, useState} from 'react'
import RecipeThumb from './RecipeThumb.tsx'
import type {Recipe} from './Recipe.ts'

// Fixed card widths and spacing (gap-3 = 16px)
const CARD_WIDTH = 200;
const SEE_MORE_WIDTH = 110;
const GAP = 16;

type RecipeRowProps = {
    recipes: Recipe[];
    // Called by the "See More" card at the end of the row
    onSeeMore: () => void;
    // Click on a recipe card; left out, clicking does nothing
    onOpen?: (recipe: Recipe) => void;
};

// One centered row of fixed-width cards: shows only as many recipes as fit (leaving room for
// the thinner "See More" card), adding or removing cards from the loaded data as the window is resized
const RecipeRow = ({recipes, onSeeMore, onOpen}: RecipeRowProps) => {
    const rowRef = useRef<HTMLDivElement>(null);
    // How many recipe cards fit beside the "See More" card (null until measured)
    const [fitCount, setFitCount] = useState<number | null>(null);

    // Recount how many cards fit whenever the row's width changes
    useEffect(() => {
        const row = rowRef.current;
        if (!row) return;
        const observer = new ResizeObserver(([entry]) => {
            const width = entry.contentRect.width;
            // Always show at least one recipe
            setFitCount(Math.max(1, Math.floor((width - SEE_MORE_WIDTH) / (CARD_WIDTH + GAP))));
        });
        observer.observe(row);
        return () => observer.disconnect();
    }, []);

    return (
        <div ref={rowRef} className="d-flex justify-content-center gap-3">
            {/* Index in key keeps it unique when ids repeat */}
            {recipes.slice(0, fitCount ?? 0).map((recipe, index) => (
                <div key={`${recipe.id}-${index}`} style={{flex: `0 0 ${CARD_WIDTH}px`}}>
                    <RecipeThumb {...recipe} onOpen={onOpen && (() => onOpen(recipe))}/>
                </div>
            ))}

            {/* Thinner and shorter than a recipe card, centered beside the row; opens the full list */}
            {fitCount !== null && (
                <div style={{flex: `0 0 ${SEE_MORE_WIDTH}px`}} className="align-self-center">
                    <button type="button" className="card recipe-thumb see-more w-100 py-4" onClick={onSeeMore}>
                        <i className="bi bi-arrow-right-circle-fill"/>
                        <span>See More</span>
                    </button>
                </div>
            )}
        </div>
    )
}
export default RecipeRow;
