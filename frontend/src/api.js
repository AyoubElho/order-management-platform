import { accessToken } from './auth.js'

const base = import.meta.env.VITE_API_BASE || '/api'

export async function request(path, options = {}) {
  const token = await accessToken()
  let response
  try {
    response = await fetch(`${base}${path}`, {
      ...options,
      signal: options.signal || (!options.method || options.method === 'GET' ? AbortSignal.timeout(10000) : undefined),
      headers: { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...options.headers, Authorization: `Bearer ${token}` },
      body: options.body ? JSON.stringify(options.body) : undefined,
    })
  } catch {
    throw new Error('Connexion impossible. Vérifiez la Gateway et les services.')
  }
  if (!response.ok) {
    const messages = {
      400: 'Les données sont invalides ou une ressource est indisponible.',
      401: 'Votre session est invalide ou a expiré. Rechargez la page pour vous reconnecter.',
      403: 'Vous ne disposez pas des droits nécessaires.',
      404: 'Cette ressource est introuvable ou n’est pas encore disponible.',
      409: 'Cette action n’est plus possible dans l’état actuel.',
      503: 'Le service est momentanément indisponible.',
    }
    throw new Error(messages[response.status] || `La requête a échoué (${response.status}).`)
  }
  return response.status === 204 ? null : response.json()
}
