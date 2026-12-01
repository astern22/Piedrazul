import { describe, it, expect, vi, afterEach } from 'vitest'

// Regresion de seguridad: la sesion simulada no puede activarse fuera de pruebas controladas
async function loadWith(dev, flag) {
  vi.resetModules()
  vi.stubEnv('DEV', dev)
  vi.stubEnv('VITE_E2E_AUTH', flag)
  window.__E2E_AUTH__ = true
  window.localStorage.setItem('piedrazul_e2e_auth', 'true')
  return import('./keycloak.js')
}

describe('Sesion simulada (seguridad)', () => {
  afterEach(() => {
    vi.unstubAllEnvs()
    delete window.__E2E_AUTH__
    window.localStorage.clear()
  })

  it.each([
    ['produccion', false, ''],
    ['produccion con la variable activada', false, 'true'],
    ['desarrollo sin habilitar', true, ''],
  ])('no se activa en %s', async (_, dev, flag) => {
    const m = await loadWith(dev, flag)
    m.setMockAuthenticated('ADMIN')
    expect(m.isE2EMode()).toBe(false)
    expect(m.default.authenticated).toBeFalsy()
  })

  it('se activa solo en desarrollo habilitado de forma explicita', async () => {
    const m = await loadWith(true, 'true')
    expect(m.isE2EMode()).toBe(true)
  })
})

describe('Sesion simulada por rol (pruebas de aceptacion)', () => {
  afterEach(() => {
    vi.unstubAllEnvs()
    delete window.__E2E_AUTH__
    delete window.__E2E_ROLE__
    window.localStorage.clear()
  })

  it('usa el rol elegido por Playwright', async () => {
    const m = await loadWith(true, 'true')
    window.localStorage.setItem('piedrazul_e2e_role', 'SCHEDULER')
    m.setMockAuthenticated()
    expect(m.default.tokenParsed.realm_access.roles).toEqual(['SCHEDULER'])
    expect(m.getMockUser().username).toBe('agendador1')
  })

  it('un rol desconocido vuelve a PATIENT', async () => {
    const m = await loadWith(true, 'true')
    window.__E2E_ROLE__ = 'ROOT'
    expect(m.getMockRole()).toBe('PATIENT')
  })
})
