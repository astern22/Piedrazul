/**
 * Helper para interceptar llamadas de red y autenticación en pruebas E2E
 * Permite ejecutar las pruebas de punta a punta tanto en modo autónomo (offline/CI)
 * como contra los contenedores reales de Docker (si E2E_USE_REAL_BACKEND=true).
 */

/**
 * Fecha de las citas de prueba: manana (hora local). Siempre es futura y esta dentro de la
 * ventana de agendamiento, asi las pruebas no caducan con el paso del tiempo.
 */
function localDateString(date) {
  const pad = n => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export const E2E_DATE = localDateString(new Date(Date.now() + 24 * 60 * 60 * 1000))

/**
 * Prepara la sesion simulada y la API simulada.
 * @param {import('@playwright/test').Page} page
 * @param {{ role?: 'PATIENT' | 'ADMIN' | 'SCHEDULER' | 'PROFESSIONAL' }} [options]
 */
export async function setupE2EEnvironment(page, { role = 'PATIENT' } = {}) {
  if (process.env.E2E_USE_REAL_BACKEND === 'true') {
    return
  }

  // 1. Inyectar cookie a nivel de contexto de navegador
  try {
    await page.context().addCookies([
      {
        name: 'piedrazul_e2e_auth',
        value: 'true',
        domain: 'localhost',
        path: '/',
        httpOnly: false,
        secure: false,
        sameSite: 'Lax',
      },
    ])
  } catch (e) {}

  // 2. Inyectar banderas en el contexto antes de que cualquier script arranque
  await page.context().addInitScript(e2eRole => {
    window.__E2E_AUTH__ = true
    window.__E2E_ROLE__ = e2eRole
    try {
      window.localStorage.setItem('piedrazul_e2e_role', e2eRole)
      window.localStorage.setItem('piedrazul_e2e_auth', 'true')
      window.sessionStorage.setItem('piedrazul_e2e_auth', 'true')
      document.cookie = 'piedrazul_e2e_auth=true; path=/'
    } catch (e) {}
  }, role)

  await page.addInitScript(e2eRole => {
    window.__E2E_AUTH__ = true
    window.__E2E_ROLE__ = e2eRole
    try {
      window.localStorage.setItem('piedrazul_e2e_role', e2eRole)
      window.localStorage.setItem('piedrazul_e2e_auth', 'true')
      window.sessionStorage.setItem('piedrazul_e2e_auth', 'true')
      document.cookie = 'piedrazul_e2e_auth=true; path=/'
    } catch (e) {}
  }, role)

  // Estado en memoria para la sesión de prueba
  const appointments = [
    {
      id: 1,
      patientId: 1,
      professionalId: 2,
      appointmentDate: E2E_DATE,
      startTime: '08:00:00',
      endTime: '08:30:00',
      status: 'SCHEDULED',
      cancellationReason: null,
    },
  ]

  const bookedSlots = new Set([`${E2E_DATE}_2_08:00`])

  const professionals = [
    {
      id: 2,
      userId: 5,
      fullName: 'Dr. Carlos Perez',
      specialtyId: 1,
      specialtyName: 'Medicina General',
      appointmentIntervalMinutes: 30,
      active: true,
    },
    {
      id: 3,
      userId: 6,
      fullName: 'Dra. Ana Gomez',
      specialtyId: 2,
      specialtyName: 'Fisioterapia',
      appointmentIntervalMinutes: 45,
      active: true,
    },
  ]

  const patientMe = {
    id: 1,
    documentNumber: '1061700101',
    fullName: 'Juan Perez',
    phone: '3120000001',
    birthDate: '1995-05-15',
    userId: 10,
  }

  // Interceptar cualquier llamada hacia Keycloak (:8081)
  await page.route(/.*:8081\/.*/, async route => {
    const url = route.request().url()
    if (url.includes('/openid-connect/auth')) {
      const parsed = new URL(url)
      const redirectUri = parsed.searchParams.get('redirect_uri') || 'http://localhost:3000/appointments'
      await route.fulfill({
        status: 302,
        headers: { Location: redirectUri },
      })
    } else {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          access_token: 'mock-jwt-token-e2e',
          expires_in: 7200,
          token_type: 'Bearer',
        }),
      })
    }
  })

  // Interceptar perfil del paciente autenticado
  await page.route('**/api/patients/me', async route => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(patientMe),
    })
  })

  // Interceptar la ventana de agendamiento configurada por el administrador (GET y PUT)
  let bookingWindowWeeks = 4
  await page.route('**/api/settings/booking-window', async route => {
    if (route.request().method() === 'PUT') {
      const data = JSON.parse(route.request().postData() || '{}')
      bookingWindowWeeks = Number(data.bookingWindowWeeks)
    }
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        bookingWindowWeeks,
        lastBookableDate: localDateString(new Date(Date.now() + bookingWindowWeeks * 7 * 24 * 60 * 60 * 1000)),
      }),
    })
  })

  // Interceptar lista de profesionales
  await page.route(/\/api\/professionals(\/active)?(\?.*)?$/, async route => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(professionals),
    })
  })

  // Interceptar cálculo de franjas horarias disponibles
  await page.route('**/api/availability/professional/*/slots**', async route => {
    const url = new URL(route.request().url())
    const date = url.searchParams.get('date') || E2E_DATE

    const allSlots = [
      { startTime: '08:00:00', endTime: '08:30:00' },
      { startTime: '08:30:00', endTime: '09:00:00' },
      { startTime: '09:00:00', endTime: '09:30:00' },
      { startTime: '10:00:00', endTime: '10:30:00' },
      { startTime: '10:30:00', endTime: '11:00:00' },
    ]

    const availableSlots = allSlots.filter(
      s => !bookedSlots.has(`${date}_2_${s.startTime.substring(0, 5)}`)
    )

    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(availableSlots),
    })
  })

  // Interceptar cancelación de citas (tanto /api/appointments/me/cancel/* como DELETE /api/appointments/*)
  await page.route(/\/api\/appointments\/(me\/cancel|\d+)(\/.*)?/, async route => {
    if (['DELETE', 'POST', 'PUT'].includes(route.request().method())) {
      try {
        const urlStr = route.request().url()
        const url = new URL(urlStr)
        const pathParts = url.pathname.split('/')
        // /api/appointments/me/cancel/:id (paciente) o /api/appointments/:id/cancel (personal)
        const id = Number(pathParts.find(part => /^\d+$/.test(part))) || 1

        let reason = 'Motivo de prueba justificado'
        if (url.searchParams.get('reason')) {
          reason = url.searchParams.get('reason')
        }
        const postData = route.request().postData()
        if (postData) {
          try {
            const parsed = JSON.parse(postData)
            if (parsed && parsed.reason) reason = parsed.reason
          } catch (e) {}
        }

        const target = appointments.find(a => a.id === id) || appointments[0]
        if (target) {
          target.status = 'CANCELLED'
          target.cancellationReason = reason
          const start5 = String(target.startTime).substring(0, 5)
          const slotKey = `${target.appointmentDate}_${target.professionalId}_${start5}`
          bookedSlots.delete(slotKey)
          await route.fulfill({
            status: 200,
            contentType: 'application/json',
            body: JSON.stringify(target),
          })
          return
        }
      } catch (e) {}

      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ id: 1, status: 'CANCELLED' }),
      })
      return
    }

    await route.fallback()
  })

  // Interceptar consultas de citas (propias del paciente y generales)
  await page.route(/\/api\/appointments(\/me)?(\?.*)?$/, async route => {
    if (route.request().method() === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(appointments),
      })
    } else {
      await route.fallback()
    }
  })

  // Interceptar creación de citas
  await page.route('**/api/appointments/create', async route => {
    const data = JSON.parse(route.request().postData() || '{}')
    const start5 = String(data.startTime || '10:00').substring(0, 5)
    const slotKey = `${data.appointmentDate}_${data.professionalId}_${start5}`

    if (bookedSlots.has(slotKey)) {
      await route.fulfill({
        status: 409,
        contentType: 'application/json',
        body: JSON.stringify({
          message: 'El horario ya no está disponible. Por favor selecciona otra franja.',
        }),
      })
      return
    }

    const newAppointment = {
      id: appointments.length + 101,
      patientId: data.patientId || 1,
      professionalId: Number(data.professionalId),
      appointmentDate: data.appointmentDate,
      startTime: data.startTime,
      endTime: data.endTime,
      status: 'SCHEDULED',
      cancellationReason: null,
    }

    appointments.push(newAppointment)
    bookedSlots.add(slotKey)

    await route.fulfill({
      status: 201,
      contentType: 'application/json',
      body: JSON.stringify(newAppointment),
    })
  })

  // ── Personal: listado enriquecido para la tabla y el CSV (RF1, RF4) ──
  await page.route(/\/api\/appointments\/list(\?.*)?$/, async route => {
    const url = new URL(route.request().url())
    const professionalId = url.searchParams.get('professionalId')
    const date = url.searchParams.get('date')
    const includeCancelled = url.searchParams.get('includeCancelled') === 'true'

    const rows = appointments
      .filter(a => !professionalId || String(a.professionalId) === professionalId)
      .filter(a => !date || a.appointmentDate === date)
      .filter(a => includeCancelled || a.status !== 'CANCELLED')
      .map(a => {
        const professional = professionals.find(p => p.id === a.professionalId)
        return {
          ...a,
          patientName: patientMe.fullName,
          documentNumber: patientMe.documentNumber,
          patientPhone: patientMe.phone,
          professionalName: professional ? professional.fullName : `Profesional #${a.professionalId}`,
          specialtyName: professional ? professional.specialtyName : null,
        }
      })

    await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(rows) })
  })

  // ── Historial por cedula (RF5) ──
  await page.route(/\/api\/appointments\/patient\/document\/[^/]+\/history$/, async route => {
    const document = decodeURIComponent(route.request().url().split('/document/')[1].split('/')[0])
    if (document !== patientMe.documentNumber) {
      await route.fulfill({
        status: 404,
        contentType: 'application/json',
        body: JSON.stringify({ message: 'No se encontró ningún paciente registrado con la cédula ingresada' }),
      })
      return
    }
    const items = [...appointments]
      .sort((a, b) => `${b.appointmentDate}${b.startTime}`.localeCompare(`${a.appointmentDate}${a.startTime}`))
      .map(a => ({
        id: a.id,
        patientId: a.patientId,
        professionalId: a.professionalId,
        appointmentDate: a.appointmentDate,
        startTime: a.startTime,
        endTime: a.endTime,
        professionalName: 'Dr. Carlos Perez',
        specialtyName: 'Medicina General',
        status: a.status,
      }))
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({ patient: { ...patientMe, email: 'paciente1@piedrazul.com' }, appointments: items }),
    })
  })

  // ── Reporte de citas por mes y medico (RF7): solo el anio actual tiene datos ──
  await page.route(/\/api\/reports\/appointments\/monthly(\?.*)?$/, async route => {
    const url = new URL(route.request().url())
    const year = Number(url.searchParams.get('year')) || new Date().getFullYear()
    const hasData = year === new Date().getFullYear()
    const carlos = [2, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]
    const ana = [0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0]
    const report = hasData
      ? {
          year,
          total: 5,
          monthlyTotals: carlos.map((value, index) => value + ana[index]),
          professionals: [
            { professionalId: 3, professionalName: 'Dra. Ana Gomez', specialtyName: 'Fisioterapia', monthlyCounts: ana, total: 2 },
            { professionalId: 2, professionalName: 'Dr. Carlos Perez', specialtyName: 'Medicina General', monthlyCounts: carlos, total: 3 },
          ],
        }
      : { year, total: 0, monthlyTotals: new Array(12).fill(0), professionals: [] }
    await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(report) })
  })

  // ── Horarios semanales del profesional (pantalla de disponibilidad) ──
  await page.route(/\/api\/availability\/professional\/\d+(\/day\/\d+)?$/, async route => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([
        { id: 1, professionalId: 2, dayOfWeek: 1, startTime: '08:00:00', endTime: '12:00:00', active: true },
      ]),
    })
  })
}

/**
 * Abre una pantalla con la sesion simulada ya activa (cualquier rol).
 * @param {import('@playwright/test').Page} page
 * @param {string} path
 */
export async function openAs(page, path) {
  await page.goto(path)
  await page.waitForSelector('.page-header h1', { timeout: 15000 })
}

/**
 * Inicia sesión como paciente y asegura estar en el panel de Citas Médicas
 */
export async function loginAsPatient(page) {
  // Navegar inicialmente a la ruta de citas
  await page.goto('/appointments')

  // Si por alguna razón la ruta redirigió a /login, pulsar "Ingresar"
  if (page.url().includes('/login')) {
    const ingresarBtn = page.getByRole('button', { name: /Ingresar/i })
    if (await ingresarBtn.isVisible({ timeout: 5000 }).catch(() => false)) {
      await ingresarBtn.click()
    }

    // Si navegó al formulario externo de Keycloak en localhost:8081
    if (page.url().includes(':8081')) {
      await page.locator('#username').fill('paciente1')
      await page.locator('#password').fill('1234')
      await page.locator('#kc-login').click()
    }
  }

  // Asegurar que estamos en /appointments
  if (!page.url().includes('/appointments')) {
    await page.goto('/appointments')
  }

  // Esperar a que el título principal de Citas Médicas sea visible
  await page.waitForSelector('.page-header h1', { timeout: 15000 })
}
