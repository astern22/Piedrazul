// @ts-check
import { defineConfig, devices } from '@playwright/test'

/**
 * Pruebas de ACEPTACION (e2e/acceptance y e2e/*.spec.js): navegador real contra el frontend
 * de desarrollo con la API simulada (deterministas, corren en el CI en cada push).
 * Las pruebas de SISTEMA contra el stack completo estan en playwright.system.config.js.
 */
export default defineConfig({
  testDir: './e2e',
  testIgnore: '**/system/**',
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
    baseURL: process.env.BASE_URL || 'http://localhost:3000',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
  ],
  /* Inicia el servidor de desarrollo del frontend automáticamente si no está corriendo */
  webServer: process.env.BASE_URL
    ? undefined
    : {
        command: 'cd frontend && npm run dev',
        url: 'http://localhost:3000',
        // Habilita la sesion simulada solo para este servidor de desarrollo de pruebas.
        // Con el backend real queda deshabilitada.
        env: { VITE_E2E_AUTH: process.env.E2E_USE_REAL_BACKEND === 'true' ? 'false' : 'true' },
        reuseExistingServer: !process.env.CI,
        timeout: 60 * 1000,
      },
})
