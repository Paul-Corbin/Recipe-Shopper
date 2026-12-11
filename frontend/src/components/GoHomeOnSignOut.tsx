import {useEffect, useRef} from 'react'
import {useNavigate} from 'react-router-dom'

// Sends you to Home whenever you go from signed in to signed out, however it happened: Sign out in the
// side menu, or the backend saying the session ended. "replace" keeps the page you were on out of the
// history, so Back doesn't return to a page meant for a signed-in user.
const GoHomeOnSignOut = ({signedIn}: {signedIn: boolean}) => {
    const navigate = useNavigate();
    const wasSignedIn = useRef(signedIn);

    useEffect(() => {
        if (wasSignedIn.current && !signedIn) {
            navigate("/", {replace: true});
            window.scrollTo({top: 0});
        }
        wasSignedIn.current = signedIn;
    }, [signedIn, navigate]);

    return null;
}
export default GoHomeOnSignOut;
