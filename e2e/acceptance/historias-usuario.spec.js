// @ts-check
import fs from 'node:fs'
import { test, expect } from '@playwright/test'
import { setupE2EEnvironment, openAs, E2E_DATE } from '../helpers/mock-api.js'

/**
 * Pruebas de ACEPTACION: cada escenario sigue un criterio de aceptacion de las historias
 * de usuario del tercer corte (Dado / Cuando / Entonces), visto desde el navegador y con
 * el rol que exige la historia. La API se simula para que los resultados sean
 * deterministas; el flujo contra el sistema real lo cubre e2e/system.
 *
 * RF2 (agendar) y RF6 (cancelar) estan en e2e/appointments-lifecycle.spec.js.
 */

test.describe('RF1 - El agendador lista las citas de un medico en una fecha', () => {
  test.beforeEach(async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'SCHEDULER' })
    await openAs(page, '/appointments')
  })

  test('CA1: con medico y fecha ve el listado y la cantidad de citas', async ({ page }) => {
    // Dado que el agendador esta en Citas Medicas
    // Cuando elige al Dr. Carlos Perez y la fecha y pulsa Buscar
    await page.locator('#filterProfId').selectOption('2')
    await page.locator('#filterDate').fill(E2E_DATE)
    await page.getByRole('button', { name: 'Buscar', exact: true }).click()

    // Entonces ve la tabla con los datos del paciente y el total
    const table = page.locator('.table-card .data-table')
    await expect(table).toContainText('Juan Perez')
    await expect(table).toContainText('1061700101')
    await expect(page.locator('.total-badge')).toContainText('Total de citas: 1')
  })

  test('CA2: sin medico ni fecha se le pide completarlos', async ({ page }) => {
    await page.getByRole('button', { name: 'Buscar', exact: true }).click()

    await expect(page.locator('.alert-error')).toContainText(
      'Selecciona el médico/terapista y la fecha para listar las citas.',
    )
  })

  test('CA3: una fecha sin citas muestra un total de cero', async ({ page }) => {
    await page.locator('#filterProfId').selectOption('3')
    await page.locator('#filterDate').fill(E2E_DATE)
    await page.getByRole('button', { name: 'Buscar', exact: true }).click()

    await expect(page.locator('.total-badge')).toContainText('Total de citas: 0')
  })
})

test.describe('RF4 - Exportar las citas de un medico y fecha a CSV', () => {
  test.beforeEach(async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'SCHEDULER' })
    await openAs(page, '/appointments')
  })

  test('CA1: descarga un archivo CSV con las citas del dia', async ({ page }) => {
    await page.locator('#filterProfId').selectOption('2')
    await page.locator('#filterDate').fill(E2E_DATE)

    const [download] = await Promise.all([
      page.waitForEvent('download'),
      page.getByRole('button', { name: /Exportar a CSV/i }).click(),
    ])

    expect(download.suggestedFilename()).toMatch(/\.csv$/)
    const content = fs.readFileSync(await download.path(), 'utf8')
    expect(content).toContain('Documento')
    expect(content).toContain('1061700101')
    expect(content).toContain('Juan Perez')
    await expect(page.locator('.alert-success')).toContainText('Se exportaron 1 cita(s)')
  })

  test('CA2: sin citas no genera un archivo vacio', async ({ page }) => {
    await page.locator('#filterProfId').selectOption('3')
    await page.locator('#filterDate').fill(E2E_DATE)
    await page.getByRole('button', { name: /Exportar a CSV/i }).click()

    await expect(page.getByText('No se encontraron registros de citas para los filtros seleccionados')).toBeVisible()
  })

  test('CA3: exige medico y fecha antes de exportar', async ({ page }) => {
    await page.getByRole('button', { name: /Exportar a CSV/i }).click()

    await expect(page.getByText(/Para exportar debes seleccionar el médico\/terapista y la fecha/)).toBeVisible()
  })
})

test.describe('RF5 - El medico consulta el historial de citas por cedula', () => {
  test.beforeEach(async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'PROFESSIONAL' })
    await openAs(page, '/appointments')
  })

  test('CA1: con una cedula registrada ve los datos y el historial', async ({ page }) => {
    await page.locator('#historyDocumentNumber').fill('1061700101')
    await page.getByRole('button', { name: /Buscar \/ Consultar/i }).click()

    await expect(page.locator('.patient-summary-box')).toContainText('Juan Perez')
    await expect(page.getByText('Historial de Citas Médicas (1)')).toBeVisible()
  })

  test('CA3: una cedula sin paciente muestra una advertencia', async ({ page }) => {
    await page.locator('#historyDocumentNumber').fill('999999')
    await page.getByRole('button', { name: /Buscar \/ Consultar/i }).click()

    await expect(page.locator('.alert-warning-custom')).toContainText(
      'No se encontró ningún paciente registrado con la cédula ingresada',
    )
  })

  test('CA4: una cedula con letras se rechaza sin consultar', async ({ page }) => {
    await page.locator('#historyDocumentNumber').fill('10AB')
    await page.getByRole('button', { name: /Buscar \/ Consultar/i }).click()

    await expect(page.getByRole('alert')).toContainText('solo acepta caracteres numéricos')
  })
})

test.describe('RF6 - Cancelacion por el personal (la cita no se borra)', () => {
  test('el agendador cancela con motivo y la cita queda como cancelada', async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'SCHEDULER' })
    await openAs(page, '/appointments')

    const row = page.locator('.table-card .data-table tbody tr', { hasText: 'Juan Perez' }).first()
    await row.getByRole('button', { name: 'Cancelar', exact: true }).click()

    const modal = page.locator('.modal-card')
    await modal.getByRole('button', { name: /Confirmar Cancelación/i }).click()
    await expect(modal.locator('.field-error')).toContainText(/obligatorio/i)

    await modal.locator('#cancellationReasonInput').fill('El medico no puede atender')
    await modal.getByRole('button', { name: /Confirmar Cancelación/i }).click()

    await expect(page.locator('.alert-success')).toContainText('cancelada exitosamente')
    await page.locator('#includeCancelled').check()
    await expect(page.locator('.table-card .data-table')).toContainText(/CANCELADA|CANCELLED/i)
  })
})

test.describe('RF7 - Reporte grafico de citas por mes y medico', () => {
  test.beforeEach(async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'PROFESSIONAL' })
    await openAs(page, '/reports')
  })

  test('CA1: muestra el grafico del anio actual con un color por medico', async ({ page }) => {
    const year = new Date().getFullYear()

    await expect(page.locator('.chart-title')).toContainText(String(year))
    await expect(page.locator('.chart-total')).toContainText('5')
    await expect(page.locator('.legend')).toContainText('Dr. Carlos Perez')
    await expect(page.locator('.legend')).toContainText('Dra. Ana Gomez')
    await expect(page.locator('.chart-svg')).toBeVisible()
  })

  test('CA2: permite elegir otro anio', async ({ page }) => {
    const previousYear = String(new Date().getFullYear() - 1)

    await page.locator('#reportYear').selectOption(previousYear)
    await page.getByRole('button', { name: 'Buscar' }).click()

    await expect(page.locator('.chart-title')).toContainText(previousYear)
    await expect(page.getByText(`No hay citas registradas en ${previousYear}.`)).toBeVisible()
  })
})

test.describe('RF3 - El administrador configura la ventana de agendamiento', () => {
  test.beforeEach(async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'ADMIN' })
    await openAs(page, '/scheduling')
  })

  test('CA1: cambia las semanas habilitadas para agendar', async ({ page }) => {
    const form = page.locator('form', { has: page.locator('#bookingWindowWeeks') })

    await form.locator('#bookingWindowWeeks').fill('6')
    await form.getByRole('button', { name: 'Guardar' }).click()

    await expect(page.locator('.alert-success')).toContainText('Ventana de agendamiento actualizada')
    await expect(page.locator('.interval-readonly').first()).toContainText('6')
  })

  test('CA2: rechaza una ventana fuera del rango permitido', async ({ page }) => {
    const form = page.locator('form', { has: page.locator('#bookingWindowWeeks') })

    await form.locator('#bookingWindowWeeks').fill('0')
    await form.getByRole('button', { name: 'Guardar' }).click()

    await expect(page.locator('.field-error').first()).toBeVisible()
    await expect(page.locator('.alert-success')).toHaveCount(0)
  })
})

test.describe('Seguridad en la interfaz - cada rol ve solo lo suyo', () => {
  test('un paciente no puede abrir los reportes', async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'PATIENT' })
    await page.goto('/reports')

    await expect(page).not.toHaveURL(/\/reports/)
  })

  test('un paciente no ve el listado del personal ni el historial por cedula', async ({ page }) => {
    await setupE2EEnvironment(page, { role: 'PATIENT' })
    await openAs(page, '/appointments')

    await expect(page.locator('#filterProfId')).toHaveCount(0)
    await expect(page.locator('#historyDocumentNumber')).toHaveCount(0)
  })
})
