import Keycloak from 'keycloak-js'

/**
 * Instancia unica del adaptador de Keycloak (OpenID Connect, Authorization Code + PKCE).
 * La configuracion viene de variables de entorno de Vite (ver .env.example).
 */
const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8081',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'piedrazul',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'piedrazul-frontend',
})

let initPromise = null

/**
 * La autenticacion simulada solo existe en el servidor de desarrollo de Vite y cuando se
 * habilita de forma explicita (Playwright). En el build de produccion DEV es false.
 */
const E2E_AUTH_ENABLED =
  import.meta.env.DEV === true && import.meta.env.VITE_E2E_AUTH === 'true'

/**
 * Detecta si la aplicacion esta ejecutandose en modo pruebas E2E o simulacion offline.
 */
export function isE2EMode() {
  if (!E2E_AUTH_ENABLED || typeof window === 'undefined') return false
  if (window.__E2E_AUTH__ === true) return true
  try {
    if (window.localStorage && window.localStorage.getItem('piedrazul_e2e_auth') === 'true') return true
    if (window.sessionStorage && window.sessionStorage.getItem('piedrazul_e2e_auth') === 'true') return true
    if (document.cookie && document.cookie.includes('piedrazul_e2e_auth=true')) return true
    if (window.location && window.location.search.includes('e2e=true')) return true
  } catch (e) {}
  return false
}

const MOCK_ROLES = ['PATIENT', 'ADMIN', 'SCHEDULER', 'PROFESSIONAL']

/** Usuario simulado de cada rol (solo pruebas de aceptacion con Playwright). */
const MOCK_USERS = {
  PATIENT: { username: 'paciente1', fullName: 'Juan Perez' },
  ADMIN: { username: 'admin', fullName: 'Administrador Piedrazul' },
  SCHEDULER: { username: 'agendador1', fullName: 'Laura Agendadora' },
  PROFESSIONAL: { username: 'medico1', fullName: 'Dr. Carlos Perez' },
}

/**
 * Rol de la sesion simulada. Playwright lo elige con window.__E2E_ROLE__ o con la clave
 * "piedrazul_e2e_role" de localStorage; por defecto es PATIENT.
 */
export function getMockRole() {
  if (typeof window === 'undefined') return 'PATIENT'
  let role = window.__E2E_ROLE__
  try {
    role = role || window.localStorage.getItem('piedrazul_e2e_role')
  } catch (e) {}
  return MOCK_ROLES.includes(role) ? role : 'PATIENT'
}

/** Datos del usuario simulado para el rol actual. */
export function getMockUser() {
  const role = getMockRole()
  const user = MOCK_USERS[role]
  return {
    username: user.username,
    fullName: user.fullName,
    email: `${user.username}@piedrazul.com`,
    roles: [role],
  }
}

/**
 * Configura la instancia de Keycloak con una sesion simulada para pruebas.
 */
export function setMockAuthenticated(role = getMockRole()) {
  if (!E2E_AUTH_ENABLED) return
  const mockUser = MOCK_USERS[role] || MOCK_USERS.PATIENT
  keycloak.authenticated = true
  keycloak.token = 'mock-jwt-token-e2e'
  keycloak.tokenParsed = {
    sub: `${mockUser.username}-e2e`,
    preferred_username: mockUser.username,
    name: mockUser.fullName,
    email: `${mockUser.username}@piedrazul.com`,
    realm_access: {
      roles: [role],
    },
    exp: Math.floor(Date.now() / 1000) + 7200,
    iat: Math.floor(Date.now() / 1000),
  }
  keycloak.isTokenExpired = () => false
  keycloak.updateToken = () => Promise.resolve(false)
  keycloak.clearToken = () => {
    keycloak.authenticated = false
    keycloak.token = null
    keycloak.tokenParsed = null
  }
}

// Si estamos en entorno de pruebas, activar el mock inmediatamente
if (isE2EMode()) {
  setMockAuthenticated()
}

/**
 * Inicializa Keycloak una sola vez. Con "check-sso" se recupera la sesion existente
 * (si el usuario ya inicio sesion) sin forzar el login. Si Keycloak no responde,
 * la app igual arranca como usuario no autenticado (o autenticado si es E2E).
 * @returns {Promise<boolean>} true si hay una sesion autenticada
 */
export function initKeycloak() {
  if (isE2EMode()) {
    setMockAuthenticated()
    if (typeof keycloak.onReady === 'function') {
      keycloak.onReady(true)
    }
    return Promise.resolve(true)
  }

  if (!initPromise) {
    initPromise = keycloak
      .init({
        onLoad: 'check-sso',
        silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
        pkceMethod: 'S256',
        checkLoginIframe: false,
      })
      .then(authenticated => {
        return authenticated
      })
      .catch(error => {
        console.warn('No se pudo inicializar Keycloak (modo offline):', error)
        if (isE2EMode()) {
          setMockAuthenticated()
          return true
        }
        return false
      })
  }
  return initPromise
}

export default keycloak
