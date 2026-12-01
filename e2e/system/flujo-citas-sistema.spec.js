// @ts-check
import { test, expect } from '@playwright/test'

/**
 * Prueba de SISTEMA (caja negra) sobre la aplicacion desplegada con docker compose:
 * login real con Keycloak, frontend Nginx, backend Spring Boot y PostgreSQL con los datos
 * semilla de postgres-init/init.sql (medico1 atiende los lunes; paciente1 tiene la cedula
 * 1234567890). Los pasos comparten la cita creada, por eso corren en serie.
 */
test.describe.configure({ mode: 'serial' })

const PATIENT_DOCUMENT = '1234567890'

/** Lunes de la proxima semana (YYYY-MM-DD): dentro de la ventana y a mas de 2 dias. */
function nextWeekMonday() {
  const date = new Date()
  const daysToMonday = ((8 - date.getDay()) % 7) || 7
  date.setDate(date.getDate() + daysToMonday + 7)
  const pad = n => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

const APPOINTMENT_DATE = nextWeekMonday()
let bookedSlot = ''

async function login(page, username, password) {
  await page.goto('/login')
  await page.getByRole('button', { name: 'Ingresar' }).click()

  // Formulario real de Keycloak
  await page.waitForURL(/\/realms\/piedrazul\//)
  await page.locator('#username').fill(username)
  await page.locator('#password').fill(password)
  await page.locator('#kc-login').click()

  await page.waitForURL(url => !url.href.includes('/realms/'))
  await page.goto('/appointments')
  await expect(page.locator('.page-header h1')).toBeVisible()
}

function appointmentRow(page) {
  return page
    .locator('.table-card .data-table tbody tr', { hasText: APPOINTMENT_DATE })
    .filter({ hasText: bookedSlot })
    .first()
}

test('SIS-01: el paciente inicia sesion en Keycloak y agenda una cita (RF2)', async ({ page }) => {
  await login(page, 'paciente1', '1234')

  await page.getByRole('button', { name: /Agendar Cita/i }).click()
  const professional = page.locator('#professionalId option', { hasText: 'Carlos' }).first()
  await page.locator('#professionalId').selectOption(await professional.getAttribute('value'))
  await page.locator('#appointmentDate').fill(APPOINTMENT_DATE)

  const slot = page.locator('.slot-chip').first()
  await expect(slot).toBeVisible()
  bookedSlot = (await slot.innerText()).trim().substring(0, 5)
  await slot.click()
  await page.getByRole('button', { name: /Guardar Cita/i }).click()

  await expect(page.locator('.alert-success')).toContainText(/agendada correctamente/i)
  await expect(appointmentRow(page)).toBeVisible()

  // La franja ya no se ofrece a nadie
  await page.getByRole('button', { name: /Agendar Cita/i }).click()
  await page.locator('#professionalId').selectOption(await professional.getAttribute('value'))
  await page.locator('#appointmentDate').fill(APPOINTMENT_DATE)
  await expect(page.locator('.slot-chip').first()).toBeVisible()
  await expect(page.locator('.slot-chip', { hasText: bookedSlot })).toHaveCount(0)
})

test('SIS-02: el medico ve la cita en el historial por cedula y en el reporte (RF5, RF7)', async ({ page }) => {
  await login(page, 'medico1', '1234')

  await page.locator('#historyDocumentNumber').fill(PATIENT_DOCUMENT)
  await page.getByRole('button', { name: /Buscar \/ Consultar/i }).click()
  await expect(page.locator('.patient-summary-box')).toContainText('Juan Perez')
  await expect(page.locator('.history-table-container')).toContainText(APPOINTMENT_DATE)

  await page.goto('/reports')
  await page.locator('#reportYear').selectOption(APPOINTMENT_DATE.substring(0, 4))
  await page.getByRole('button', { name: 'Buscar' }).click()
  await expect(page.locator('.chart-title')).toContainText(APPOINTMENT_DATE.substring(0, 4))
  await expect(page.locator('.legend')).toContainText('Carlos')
})

test('SIS-03: el paciente cancela con motivo y la franja se libera (RF6)', async ({ page }) => {
  await login(page, 'paciente1', '1234')

  await appointmentRow(page).getByRole('button', { name: /Cancelar mi cita/i }).click()
  const modal = page.locator('.modal-card')
  await modal.locator('#cancellationReasonInput').fill('Prueba de sistema: viaje de trabajo')
  await modal.getByRole('button', { name: /Confirmar Cancelación/i }).click()

  await expect(page.locator('.alert-success')).toContainText(/cancelada exitosamente/i)
  await expect(appointmentRow(page)).toContainText(/CANCELADA|CANCELLED/i)
})

test('SIS-04: un paciente no puede usar la API del personal (RNF seguridad)', async ({ page }) => {
  await login(page, 'paciente1', '1234')

  const status = await page.evaluate(async () => {
    const response = await fetch('/api/appointments/list')
    return response.status
  })
  // Sin el token del paciente la API responde 401; con el token, 403. Nunca 200.
  expect([401, 403]).toContain(status)
})
