import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
// Bootstrap styles, JS (needed for the offcanvas menu) and icons
import 'bootstrap/dist/css/bootstrap.min.css'
import 'bootstrap/dist/js/bootstrap.bundle.min.js'
import 'bootstrap-icons/font/bootstrap-icons.css'
// The light and dark themes' colors first, so the other styles can use them
import './styles/theme.css'
import './styles/menu.css'
import './styles/main.css'
import App from './App.tsx'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
