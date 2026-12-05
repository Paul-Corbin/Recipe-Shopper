import type {ReactNode} from 'react'
import {Navigate} from 'react-router-dom'

type RequireSignInProps = {
    signedIn: boolean;
    children: ReactNode;
};

// Wraps a page that needs a signed-in user: shows it when signed in, otherwise sends you to Home.
// "replace" keeps the blocked page out of the browser history, so Back doesn't bounce you to it again.
const RequireSignIn = ({signedIn, children}: RequireSignInProps) => {
    return signedIn ? children : <Navigate to="/" replace/>;
}
export default RequireSignIn;
