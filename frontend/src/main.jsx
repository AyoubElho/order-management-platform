import React from 'react'
import { createRoot } from 'react-dom/client'
import App from './App.jsx'
import { auth } from './auth.js'
import './style.css'

const root = createRoot(document.getElementById('root'))
root.render(<main className="auth-message">Connexion en cours…</main>)
auth.init({ onLoad: 'login-required', pkceMethod: 'S256', responseMode: 'query', checkLoginIframe: false })
  .then((authenticated) => {
    if (authenticated) root.render(<React.StrictMode><App /></React.StrictMode>)
  })
  .catch(() => root.render(<main className="auth-message"><h1>Connexion indisponible</h1><p>Vérifiez que Keycloak est démarré, puis rechargez cette page.</p></main>))
