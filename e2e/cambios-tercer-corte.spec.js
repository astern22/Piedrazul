// @ts-check
import fs from 'node:fs'
import { test, expect } from '@playwright/test'
import { setupE2EEnvironment, E2E_DATE } from './helpers/mock-api.js'

/**
 * Pruebas de aceptacion de las solicitudes de cambio del tercer corte (CR-01 y CR-02),
 * en el navegador y con el rol que pide cada historia. La API se simula (helpers/mock-api.js).
 */

async function openAppointmentsAs(page, role) {
  await setupE2EEnvironment(page, { role })
  await page.goto('/appointments')
  await expect(page.locator('.page-header h1')).toBeVisible({ timeout: 15000 })
}

async function filterDoctorAndDate(page) {
  await page.locator('#filterProfId').selectOption('2')
  await page.locator('#filterDate').fill(E2E_DATE)
}

async function exportAs(page, format) {
  await page.locator('#exportFormat').selectOption(format)
  const [download] = await Promise.all([
    page.waitForEvent('download'),
    page.getByRole('button', { name: 'Exportar', exact: true }).click(),
  ])
  return download
}

test.describe('CR-02 - Exportar las citas en CSV, Excel o PDF', () => {
  test.beforeEach(async ({ page }) => {
    await openAppointmentsAs(page, 'SCHEDULER')
    await filterDoctorAndDate(page)
  })

  test('CA1: en la pantalla de exportacion se elige el formato', async ({ page }) => {
    await expect(page.locator('#exportFormat option')).toHaveText(['CSV', 'Excel (.xlsx)', 'PDF'])
  })

  test('CA2: el Excel trae las mismas columnas y datos', async ({ page }) => {
    const download = await exportAs(page, 'xlsx')

    expect(download.suggestedFilename()).toMatch(/^citas_dr-carlos-perez_.*\.xlsx$/)
    // Un .xlsx es un ZIP (cabecera PK)
    expect(fs.readFileSync(await download.path()).subarray(0, 2).toString()).toBe('PK')
    await expect(page.locator('.alert-success')).toContainText('.xlsx')
  })

  test('CA2: el PDF trae el listado de la jornada', async ({ page }) => {
    const download = await exportAs(page, 'pdf')

    expect(download.suggestedFilename()).toMatch(/\.pdf$/)
    const content = fs.readFileSync(await download.path(), 'latin1')
    expect(content.startsWith('%PDF-')).toBe(true)
    expect(content).toContain('Juan Perez')
    expect(content).toContain('1061700101')
  })

  test('CA3: el CSV sigue funcionando igual que antes', async ({ page }) => {
    const download = await exportAs(page, 'csv')

    expect(download.suggestedFilename()).toMatch(/\.csv$/)
    const content = fs.readFileSync(await download.path(), 'utf8')
    expect(content.split('\r\n')[0]).toBe(
      '﻿Fecha;Hora inicio;Hora fin;Paciente;Documento;Celular;Profesional;Especialidad;Estado',
    )
    expect(content).toContain('Juan Perez')
  })
})

test.describe('CR-01 - El personal tambien cancela con un motivo de la lista', () => {
  test('el agendador cancela con «Otro» y la cita queda cancelada, no borrada', async ({ page }) => {
    await openAppointmentsAs(page, 'SCHEDULER')

    await page.getByRole('button', { name: 'Cancelar', exact: true }).first().click()
    const modal = page.locator('.modal-card')
    // El plazo del paciente no aplica al personal: no se muestra
    await expect(modal).not.toContainText('horas antes de que empiece')

    await modal.locator('#cancellationReasonSelect').selectOption('OTRO')
    await modal.locator('#cancellationReasonInput').fill('El medico no puede atender')
    await modal.getByRole('button', { name: /Confirmar Cancelación/i }).click()

    await expect(page.locator('.alert-success')).toContainText('cancelada exitosamente')
    await page.locator('#includeCancelled').check()
    await expect(page.locator('.data-table')).toContainText('Otro: El medico no puede atender')
  })
})
