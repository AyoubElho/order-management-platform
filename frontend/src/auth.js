import Keycloak from 'keycloak-js'

export const auth = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8090',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'order-platform',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'order-frontend',
})

export async function accessToken() {
  try {
    await auth.updateToken(30)
    if (auth.token) return auth.token
  } catch {
    auth.clearToken()
  }
  throw new Error('Votre session a expiré. Rechargez la page pour vous reconnecter.')
}
