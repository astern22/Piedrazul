// @ts-check
import { defineConfig, devices } from '@playwright/test'

/**
 * Pruebas de SISTEMA: el navegador recorre la aplicacion desplegada con docker compose
 * (frontend Nginx + backend + PostgreSQL + Keycloak), sin ningun simulador.
 *
 *   docker compose up -d --build
 *   npx playwright test -c playwright.system.config.js
 *
 * SYSTEM_BASE_URL permite apuntar a otro despliegue (por ejemplo el de la nube).
 */
export default defineConfig({
  testDir: './e2e/system',
  timeout: 90 * 1000,
  expect: { timeout: 15000 },
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  reporter: [
    ['list'],
    ['html', { outputFolder: 'playwright-report-system', open: 'never' }],
  ],
  use: {
    baseURL: process.env.SYSTEM_BASE_URL || 'http://localhost:3000',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
})
