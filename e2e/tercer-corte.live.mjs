
import { mkdir, readFile, writeFile } from 'node:fs/promises'
import { createRequire } from 'node:module'
import { join, resolve } from 'node:path'

const source = resolve(process.env.PZ_TEST_REPO || process.cwd())
const output = resolve(process.env.PZ_TEST_OUTPUT || 'test-results/tercer-corte')
const requireFromApp = createRequire(join(source, 'package.json'))
const { chromium, expect } = requireFromApp('@playwright/test')
const app = process.env.PZ_TEST_URL || 'http://localhost:3000'
const appUrl = new URL(app)
if (appUrl.protocol !== 'http:' || appUrl.hostname !== 'localhost' || appUrl.origin !== app) {
  throw new Error('Las pruebas con las cuentas sintéticas solo se ejecutan en un origen HTTP local.')
}

const realm = JSON.parse(await readFile(join(source, 'keycloak/piedrazul-realm.json'), 'utf8'))
const outcomes = []
const browser = await chromium.launch()
await mkdir(output, { recursive: true })

function mark(id, actual) {
  outcomes.push({ id, actual })
  console.log(id + ' | ' + actual)
}

function dateAfter(offset) {
  const date = new Date()
  date.setUTCDate(date.getUTCDate() + offset)
  return date.toISOString().slice(0, 10)
}

async function signIn(username, target) {
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } })
  const credential = realm.users.find(user => user.username === username)?.credentials[0]?.value
  if (!credential) throw new Error('La cuenta sintética no está disponible en la configuración local.')
  await page.goto(app + target)
  await page.getByRole('button', { name: /ingresar/i }).click()
  await expect(page.locator('#username')).toBeVisible()
  const identity = new URL(page.url())
  if (identity.protocol !== 'http:' || identity.hostname !== 'localhost') {
    throw new Error('La identidad de prueba no se resolverá contra un servidor externo.')
  }
  await page.locator('#username').fill(username)
  await page.locator('#password').fill(credential)
  const requestPromise = page.waitForRequest(request =>
    request.url().startsWith(app + '/api/') && Boolean(request.headers().authorization))
  await page.locator('#kc-login').click()
  const request = await requestPromise
  const authorization = request.headers().authorization
  await expect(page).toHaveURL(new RegExp(app + target))
  return { page, headers: { authorization } }
}

async function checkReport() {
  const { page } = await signIn('medico1', '/reports')
  const yearSelector = page.locator('#reportYear')
  const yearWithData = '2026'
  await yearSelector.selectOption(yearWithData)
  const responsePromise = page.waitForResponse(response => response.url().includes('/api/reports/appointments/monthly'))
  await page.getByRole('button', { name: 'Buscar' }).click()
  const response = await responsePromise
  expect(response.status()).toBe(200)
  expect(new URL(response.url()).searchParams.get('year')).toBe(yearWithData)
  const report = await response.json()
  expect(report.year).toBe(Number(yearWithData))
  expect(report.total).toBeGreaterThan(0)
  expect(report.professionals.length).toBeGreaterThan(0)
  for (const professional of report.professionals) expect(professional.monthlyCounts).toHaveLength(12)
  await expect(page.getByRole('img', { name: /Gráfico de barras/ })).toBeVisible()
  await expect(page.getByText('Total del año:', { exact: false })).toBeVisible()
  await page.locator('main').screenshot({ path: join(output, 'rf7-reporte.png') })
  const emptyYear = '2022'
  await yearSelector.selectOption(emptyYear)
  const emptyResponse = page.waitForResponse(response => response.url().includes('/api/reports/appointments/monthly'))
  await page.getByRole('button', { name: 'Buscar' }).click()
  const responseWithoutData = await emptyResponse
  expect(responseWithoutData.status()).toBe(200)
  expect((await responseWithoutData.json()).total).toBe(0)
  await expect(page.getByText('No hay citas registradas en ' + emptyYear + '.')).toBeVisible()
  mark('RF7', 'HTTP 200 para 2026 y 2022. Series en el gráfico: ' + report.professionals.length + '. Total de citas en 2026: ' + report.total + '. Sin citas en 2022.')
}

async function checkCancellation() {
  const { page, headers } = await signIn('paciente1', '/appointments')
  await expect(page.getByRole('heading', { name: /Gestion de Citas Medicas/i })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('heading', { name: /Gestion de Citas Medicas/i })).toBeVisible()
  const existingResponse = await page.request.get(app + '/api/appointments/me', { headers })
  expect(existingResponse.status()).toBe(200)
  const existing = await existingResponse.json()
  const past = existing.find(row => row.appointmentDate < dateAfter(0) && row.status === 'SCHEDULED')
  if (past) {
    const late = await page.request.post(app + '/api/appointments/me/cancel/' + past.id, {
      headers, data: { reason: 'OTRO', detail: 'Verificación local del plazo de cancelación' },
    })
    expect(late.status()).toBe(400)
    expect(JSON.stringify(await late.json())).toMatch(/menos de dos dias/i)
    mark('RF6 plazo', 'HTTP 400 al intentar cancelar una cita sintética fuera del plazo.')
  }
  await page.getByRole('button', { name: /Agendar Cita/i }).click()
  const select = page.locator('#professionalId')
  await expect(select.locator('option').nth(1)).toBeAttached()
  const professionalId = await select.locator('option').nth(1).getAttribute('value')
  await select.selectOption(professionalId)

  let selectedDate
  let slotLabel
  for (let offset = 3; offset <= 10; offset++) {
    const candidate = dateAfter(offset)
    const responsePromise = page.waitForResponse(response => response.url().includes('/slots') && response.url().includes(candidate))
    await page.locator('#appointmentDate').fill(candidate)
    const response = await responsePromise
    expect(response.status()).toBe(200)
    const slots = await response.json()
    if (!slots.length) continue
    const slot = page.locator('.slot-chip').first()
    await expect(slot).toBeVisible()
    slotLabel = (await slot.innerText()).trim()
    await slot.click()
    selectedDate = candidate
    break
  }
  if (!selectedDate) throw new Error('No se encontró un turno local dentro de la ventana de prueba.')

  const creation = page.waitForResponse(response => response.url().endsWith('/api/appointments/create'))
  await page.getByRole('button', { name: /Guardar Cita/i }).click()
  const createdResponse = await creation
  expect(createdResponse.status()).toBe(200)
  const created = await createdResponse.json()
  let cancellationCompleted = false
  try {
    const row = page.locator('.data-table tbody tr').filter({
      has: page.getByRole('cell', { name: '#' + created.id, exact: true }),
    })
    await expect(row).toBeVisible()
    const cancelButton = row.getByRole('button', { name: /Cancelar mi cita|Cancelar/i })
    await cancelButton.click()
    const dialog = page.getByRole('dialog', { name: /Cancelar Cita Médica/i })
    const reason = page.locator('#cancellationReasonSelect')
    const confirm = page.getByRole('button', { name: /Confirmar Cancelación/i })
    await expect(reason).toBeVisible()
    await expect(reason).toBeFocused()
    await expect(dialog.getByText(/horas antes de que empiece/i)).toBeVisible()
    await reason.press('Escape')
    await expect(dialog).toBeHidden()
    await expect(cancelButton).toBeFocused()
    await cancelButton.click()
    await confirm.click()
    await expect(dialog.getByRole('alert')).toHaveText('Selecciona el motivo de la cancelación.')
    await expect(row).toContainText(/PROGRAMADA|SCHEDULED/i)
    await page.locator('.modal-card').screenshot({ path: join(output, 'rf6-justificacion.png') })
    await reason.selectOption('OTRO')
    await dialog.locator('#cancellationReasonInput').fill('Cita sintética de aceptación del tercer corte')
    await expect(confirm).toBeEnabled()
    const completion = page.waitForResponse(response => response.url().includes('/api/appointments/me/cancel/' + created.id))
    await confirm.click()
    const canceled = await completion
    expect(canceled.status()).toBe(200)
    expect((await canceled.json()).status).toBe('CANCELLED')
    cancellationCompleted = true
    await expect(row).toContainText(/CANCELADA|CANCELLED/i)
    await page.locator('.alert-success').screenshot({ path: join(output, 'rf6-confirmacion.png') })
    await page.getByRole('button', { name: /Agendar Cita/i }).click()
    await page.locator('#professionalId').selectOption(professionalId)
    await page.locator('#appointmentDate').fill(selectedDate)
    await expect(page.locator('.slot-chip', { hasText: slotLabel })).toBeVisible()
    mark('RF6', 'Justificación obligatoria, cancelación HTTP 200, estado CANCELLED y turno visible nuevamente.')
    await page.getByRole('button', { name: /Cerrar sesi[oó]n|Salir/i }).click()
    await page.waitForURL(app + '/')
    await expect(page.getByRole('link', { name: /ingresar/i })).toBeVisible()
    await page.goto(app + '/appointments')
    await expect(page.getByRole('button', { name: /ingresar/i })).toBeVisible()
    mark('Sistema', 'Keycloak autenticó al paciente; la sesión persistió al recargar y la ruta protegida exigió autenticación tras el cierre.')
    mark('Usabilidad RF6', 'El diálogo muestra el plazo vigente de cancelación, enfoca el motivo, se cierra con Escape y devuelve el foco al botón de cancelación.')
  } finally {
    if (!cancellationCompleted) {
      await page.request.post(app + '/api/appointments/me/cancel/' + created.id, {
        headers, data: { reason: 'OTRO', detail: 'Limpieza de cita sintética de aceptación' },
      })
    }
  }
}

let hasFailure = false
try {
  for (const check of [checkReport, checkCancellation]) {
    try {
      await check()
    } catch (error) {
      hasFailure = true
      mark(check.name, 'FALLÓ: ' + error.message)
    }
  }
} finally {
  await browser.close()
  await writeFile(join(output, 'ejecucion-local.json'), JSON.stringify(outcomes, null, 2) + '\n')
}
if (hasFailure) process.exitCode = 1
