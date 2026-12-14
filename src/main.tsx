import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import '@fontsource/big-shoulders-display/latin-800'
import '@fontsource/big-shoulders-display/latin-900'
import '@fontsource/barlow-semi-condensed/latin-400'
import '@fontsource/barlow-semi-condensed/latin-500'
import '@fontsource/barlow-semi-condensed/latin-600'
import '@fontsource/martian-mono/latin-400'
import '@fontsource/martian-mono/latin-500'
import './index.css'
import App from './App.tsx'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
