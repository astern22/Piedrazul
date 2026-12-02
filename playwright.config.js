import { defineConfig, devices } from '@playwright/test'
import { expect } from '@playwright/test'

const E2E_PORT = 3001
const E2E_URL = `http://localhost:${E2E_PORT}`

export default defineConfig({
  testDir: './e2e',
  timeout: 30 * 1000,
  expect: {
    timeout: 5000,
  },
  fullyParallel: false,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: 1,
  reporter: [
    ['list'],
    ['html', { outputFolder: 'playwright-report', open: 'never' }],
  ],
  use: {
    baseURL: process.env.BASE_URL || E2E_URL,
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
  },
  webServer: process.env.BASE_URL
    ? undefined
    : {
        command: `cd frontend && npm run dev -- --port ${E2E_PORT}`,
        url: E2E_URL,
        env: {
          VITE_E2E_AUTH: process.env.E2E_USE_REAL_BACKEND === 'true' ? 'false' : 'true',
        },
        reuseExistingServer: false,
        timeout: 60 * 1000,
      },
});

export async function loginAsPatient(page) {
  await page.goto('/appointments')

  if (page.url().includes('/login')) {
    await page.getByRole('button', { name: /Ingresar/i }).click()

    await page.waitForURL(/(:8081|\/appointments)/)

    if (page.url().includes(':8081')) {
      await page.locator('#username').fill('paciente1')
      await page.locator('#password').fill('1234')
      await page.locator('#kc-login').click()
      await page.waitForURL('**/appointments**')
    }
  }

  await expect(page.locator('.page-header h1')).toBeVisible({ timeout: 15000 })
}
