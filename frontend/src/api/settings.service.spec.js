import { describe, it, expect, vi, beforeEach } from 'vitest'
import { settingsService } from './settings.service.js'
import { appointmentService } from './appointment.service.js'
import apiClient from './client.js'

vi.mock('./client.js', () => ({
  default: {
    get: vi.fn(),
    put: vi.fn(),
  },
}))

describe('settingsService (E3-HU01: ventana de agendamiento)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('getBookingWindow: consulta la ventana vigente', async () => {
    const mock = { bookingWindowWeeks: 4, lastBookableDate: '2026-12-27' }
    apiClient.get.mockResolvedValueOnce({ data: mock })

    const result = await settingsService.getBookingWindow()

    expect(apiClient.get).toHaveBeenCalledWith('/api/settings/booking-window')
    expect(result).toEqual(mock)
  })

  it('updateBookingWindow: envia las semanas como numero con PUT', async () => {
    const mock = { bookingWindowWeeks: 6, lastBookableDate: '2027-01-10' }
    apiClient.put.mockResolvedValueOnce({ data: mock })

    const result = await settingsService.updateBookingWindow('6')

    expect(apiClient.put).toHaveBeenCalledWith('/api/settings/booking-window', {
      bookingWindowWeeks: 6,
    })
    expect(result).toEqual(mock)
  })
})

describe('appointmentService.list (E4-HU01: listar citas)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('list: consulta /api/appointments/list con profesional y fecha', async () => {
    const mock = [{ id: 1, patientName: 'Ana Gomez', documentNumber: '111' }]
    apiClient.get.mockResolvedValueOnce({ data: mock })

    const result = await appointmentService.list({ professionalId: 2, date: '2026-12-01' })

    expect(apiClient.get).toHaveBeenCalledWith('/api/appointments/list', {
      params: { professionalId: 2, date: '2026-12-01', includeCancelled: false },
    })
    expect(result).toEqual(mock)
  })

  it('list: puede pedir tambien las canceladas', async () => {
    apiClient.get.mockResolvedValueOnce({ data: [] })

    await appointmentService.list({
      professionalId: 2,
      date: '2026-12-01',
      includeCancelled: true,
    })

    expect(apiClient.get).toHaveBeenCalledWith('/api/appointments/list', {
      params: { professionalId: 2, date: '2026-12-01', includeCancelled: true },
    })
  })

  it('list: sin filtros no envia profesional ni fecha', async () => {
    apiClient.get.mockResolvedValueOnce({ data: [] })

    await appointmentService.list()

    const [, config] = apiClient.get.mock.calls[0]
    expect(config.params.professionalId).toBeUndefined()
    expect(config.params.date).toBeUndefined()
  })

  it('getCancellationPolicy: consulta el plazo y los motivos (CR-01)', async () => {
    const policy = { minNoticeHours: 48, reasons: [{ code: 'VIAJE', label: 'Viaje', requiresDetail: false }] }
    apiClient.get.mockResolvedValueOnce({ data: policy })

    await expect(settingsService.getCancellationPolicy()).resolves.toEqual(policy)
    expect(apiClient.get).toHaveBeenCalledWith('/api/settings/cancellation-policy')
  })

  it('updateCancellationPolicy: envia las horas como numero (CR-01)', async () => {
    apiClient.put.mockResolvedValueOnce({ data: { minNoticeHours: 24, reasons: [] } })

    await settingsService.updateCancellationPolicy('24')

    expect(apiClient.put).toHaveBeenCalledWith('/api/settings/cancellation-policy', { minNoticeHours: 24 })
  })
})
