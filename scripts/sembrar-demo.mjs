
import { randomBytes } from 'node:crypto'
import { mkdir, readFile, writeFile } from 'node:fs/promises'
import { chromium } from '@playwright/test'

const app = 'http://localhost:13000'
const identity = 'http://localhost:18081'
const realm = JSON.parse(await readFile(new URL('../keycloak/piedrazul-realm.json', import.meta.url), 'utf8'))
const admin = realm.users.find(user => user.username === 'admin')
if (!admin?.credentials?.[0]?.value) throw new Error('Falta la cuenta administrativa de este entorno.')

const accounts = [
  { role: 'PATIENT', username: 'demo.valeria.munoz', fullName: 'Valeria Muñoz Rojas', documentNumber: '9900000041' },
  { role: 'PATIENT', username: 'demo.santiago.paz', fullName: 'Santiago Paz Velasco', documentNumber: '9900000042' },
  { role: 'PATIENT', username: 'demo.camila.torres', fullName: 'Camila Torres Narváez', documentNumber: '9900000043' },
  { role: 'PROFESSIONAL', username: 'demo.lucia.cifuentes', fullName: 'Lucía Cifuentes Rivas', specialty: 'Medicina general', interval: 30, days: [1, 3, 5], start: '08:00:00', end: '12:00:00' },
  { role: 'PROFESSIONAL', username: 'demo.andres.samboni', fullName: 'Andrés Samboní Medina', specialty: 'Pediatría', interval: 30, days: [2, 4, 5], start: '14:00:00', end: '17:00:00' },
  { role: 'PROFESSIONAL', username: 'demo.elena.ordonez', fullName: 'Elena Ordóñez Castro', specialty: 'Fisioterapia', interval: 45, days: [1, 3, 4], start: '13:00:00', end: '16:00:00' },
  { role: 'SCHEDULER', username: 'demo.natalia.calambas', fullName: 'Natalia Calambás Soto' },
  { role: 'SCHEDULER', username: 'demo.mateo.solarte', fullName: 'Mateo Solarte Peña' },
]
const output = new URL('../test-results/tercer-corte/', import.meta.url)
const credentialPath = new URL('credenciales-demo-local.txt', output)
await mkdir(output, { recursive: true })
let password
try {
  const text = await readFile(credentialPath, 'utf8')
  password = text.match(/^Contraseña común: (.+)$/m)?.[1]?.trim()
  if (!password) throw new Error('El archivo de credenciales existente no tiene el formato esperado.')
} catch (error) {
  if (error.code !== 'ENOENT') throw error
}

const browser = await chromium.launch()
async function login(username, credential, expectedRole, target) {
  const context = await browser.newContext()
  const page = await context.newPage()
  try {
    await page.goto(app + target)
    await page.getByRole('button', { name: /ingresar/i }).click()
    await page.locator('#username').waitFor()
    if (new URL(page.url()).origin !== identity) throw new Error('El origen de Keycloak no es el de demostración.')
    await page.locator('#username').fill(username)
    await page.locator('#password').fill(credential)
    const tokenResponse = page.waitForResponse(response =>
      response.request().method() === 'POST' && response.url() === identity + '/realms/piedrazul/protocol/openid-connect/token')
    await page.locator('#kc-login').click()
    const response = await tokenResponse
    if (!response.ok()) throw new Error('Keycloak rechazó el inicio de sesión de ' + username)
    const { access_token } = await response.json()
    const claims = JSON.parse(Buffer.from(access_token.split('.')[1], 'base64url').toString('utf8'))
    if (claims.preferred_username !== username || !claims.realm_access?.roles?.includes(expectedRole)) {
      throw new Error('El rol de ' + username + ' no coincide con el esperado.')
    }
    await page.waitForURL(url => url.origin === app && url.pathname !== '/login', {waitUntil: 'domcontentloaded'})
    if (new URL(page.url()).pathname !== target) await page.goto(app + target)
    if (new URL(page.url()).pathname !== target) throw new Error(username + ' no pudo abrir ' + target)
    const heading = await page.getByRole('heading', { level: 1 }).first().innerText()
    return { token: access_token, heading }
  } finally {
    await context.close()
  }
}
async function request(route, token, data, allowed = [200, 201]) {
  const response = await fetch(app + route, {
    method: data === undefined ? 'GET' : 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: 'Bearer ' + token } : {}),
    },
    signal: AbortSignal.timeout(15000),
    ...(data === undefined ? {} : { body: JSON.stringify(data) }),
  })
  const result = await response.json().catch(() => null)
  if (!allowed.includes(response.status)) {
    const message = [result?.message, result?.error].filter(v => typeof v === 'string').join(' · ')
    throw new Error(route + ' respondió HTTP ' + response.status + (message ? ': ' + message : ''))
  }
  return result
}
function bookingDates() {
  const now = new Date()
  return Array.from({length: 10}, (_, i) => {
    const date = new Date(now)
    date.setUTCDate(now.getUTCDate() + i + 2)
    return date.toISOString().slice(0, 10)
  })
}
try {
  const { token } = await login('admin', admin.credentials[0].value, 'ADMIN', '/users')
  const specialties = await request('/api/specialties', token)
  const professionals = await request('/api/professionals', token)
  const schedulers = await request('/api/users/schedulers', token)
  const patients = await request('/api/patients', token)
  if (!password) {
    const existing = accounts.some(account =>
      patients.some(patient => account.documentNumber && patient.documentNumber === account.documentNumber)
      || professionals.some(professional => account.specialty && professional.fullName === account.fullName)
      || schedulers.some(scheduler => scheduler.username === account.username))
    if (existing) {
      throw new Error('Esta demo ya tiene cuentas. Copia el archivo credenciales-demo-local.txt de la carpeta con la que las creaste.')
    }
    password = 'PzDemo!' + randomBytes(9).toString('base64url') + '9a'
    const rows = accounts.map(a => [a.role, a.fullName, a.username, a.specialty ?? ''].join(' | '))
    await writeFile(credentialPath, ['Piedra Azul · cuentas ficticias de demostración local', app, 'Contraseña común: ' + password, '', ...rows, ''].join('\n'), {flag:'wx'})
  }
  for (const a of accounts) {
    const dto = { username: a.username, fullName: a.fullName, password, email: a.username + '@example.com' }
    if (a.role === 'PATIENT' && !patients.some(p => p.documentNumber === a.documentNumber)) {
      await request('/auth/register', null, { ...dto, documentNumber: a.documentNumber })
    }
    if (a.role === 'SCHEDULER' && !schedulers.some(s => s.username === a.username)) {
      await request('/api/users/schedulers', token, dto)
    }
    if (a.role === 'PROFESSIONAL') {
      let specialty = specialties.find(s => s.name === a.specialty)
      if (!specialty) {
        specialty = await request('/api/specialties', token, { name: a.specialty })
        specialties.push(specialty)
      }
      let professional = professionals.find(p => p.fullName === a.fullName && p.specialtyId === specialty.id)
      if (!professional) professional = await request('/api/professionals/register', token, {
        ...dto, specialtyId: specialty.id, appointmentIntervalMinutes: a.interval,
      })
      const route = '/api/availability/professional/' + professional.id
      const availability = await request(route, token)
      for (const dayOfWeek of a.days) {
        if (!availability.some(block => block.dayOfWeek === dayOfWeek && block.startTime?.slice(0,5) === a.start.slice(0,5))) {
          await request('/api/availability', token, { professionalId: professional.id, dayOfWeek, startTime: a.start, endTime: a.end })
        }
      }
      let available = false
      for (const date of bookingDates()) {
        const matches = a.days.includes(new Date(date + 'T12:00:00Z').getUTCDay() || 7)
        if (!matches) continue
        const slots = await request(route + '/slots?date=' + date, token)
        if (Array.isArray(slots) && slots.length) {
          console.log(a.specialty + ' | ' + slots.length + ' turnos disponibles el ' + date)
          available = true
          break
        }
      }
      if (!available) throw new Error('No se encontraron turnos para ' + a.specialty)
    }
    console.log(a.role + ' | ' + a.fullName + ' | ' + a.username)
  }
  for (const a of accounts) {
    const target = { PATIENT: '/appointments', PROFESSIONAL: '/reports', SCHEDULER: '/scheduling' }[a.role]
    const { heading } = await login(a.username, password, a.role, target)
    console.log('Verificado | ' + a.username + ' | ' + heading)
  }
} finally {
  await browser.close()
}
