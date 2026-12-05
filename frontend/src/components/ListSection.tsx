import {useNavigate} from 'react-router-dom'
import RecipeRow from './RecipeRow.tsx'
import type {Recipe} from './Recipe.ts'

type ListSectionProps = {
    id: string;
    title: string;
    recipes: Recipe[];
};

// One list on the Lists page: bold title with a light underline, a single centered row of fixed-width cards,
// and a matching light line underneath
const ListSection = ({id, title, recipes}: ListSectionProps) => {
    const navigate = useNavigate();

    return (
        <section className="mb-4 pb-3 border-bottom border-light border-opacity-25">
            <h2 className="fw-bold text-white border-bottom border-light border-opacity-25 pb-2 mb-3">{title}</h2>
            <RecipeRow recipes={recipes} onSeeMore={() => navigate(`/lists/${id}`)}/>
        </section>
    )
}
export default ListSection;
